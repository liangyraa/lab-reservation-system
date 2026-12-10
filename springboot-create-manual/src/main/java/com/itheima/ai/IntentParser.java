package com.itheima.ai;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 轻量中文意图解析器（规则式，无外部依赖）。
 *
 * <p>把「明天下午两点约 B203 两个小时做实验」这类自然语言拆成
 * 结构化字段：意图类型、日期、开始时间、时长。刻意不依赖分词器与大模型，
 * 原因有二：</p>
 * <ol>
 *   <li>预约场景的句式高度收敛（时间 + 实验室 + 时长），规则命中率足够；</li>
 *   <li>答辩现场可能没有网络，规则解析保证功能永远可用，大模型只做"增强"。</li>
 * </ol>
 *
 * <p>覆盖的时间表达：今天/明天/后天/大后天、周X、HH:mm、X点(Y分)、下午三点半、X个小时。</p>
 */
@Component
public class IntentParser {

    /** 时段区间：14:00-16:00 / 14：30到16：00 */
    private static final Pattern TIME_RANGE = Pattern.compile(
            "([0-9]{1,2})[:：]([0-9]{2})\\s*[-~—～到至]\\s*([0-9]{1,2})[:：]([0-9]{2})");

    /**
     * 单个时刻：14:30 / 下午两点 / 9点一刻 / 10点30
     *
     * <p>中文数字用「单个数字 / 十X / X十 / X十Y」四种形态显式枚举，而不是
     * {@code [一二两三...]{1,3}} 这种区间写法——否则「周三两点」会被贪婪地吃成
     * 「三两 + 点」，解析成 3 点。</p>
     */
    private static final Pattern SINGLE_TIME = Pattern.compile(
            "([0-9]{1,2}|[一二两三四五六七八九]|十[一二三四五六七八九]?|[一二三四五六七八九]?十[一二三四五六七八九]?)"
                    + "\\s*[点时:：]\\s*(半|[0-9]{1,2}|一刻|三刻)?");

    /**
     * 时长：两个小时 / 一个半小时 / 半小时
     *
     * <p>数字部分必须是「纯阿拉伯数字」或「纯中文数字」二选一——
     * 否则「B202一个半小时」会让 {@code [0-9一二三...]{1,3}} 贪婪吃成「202一」，
     * 解析失败后退化成半小时。</p>
     */
    private static final Pattern DURATION = Pattern.compile(
            "([0-9]{1,3}|[一二两三四五六七八九十]{1,3})\\s*个?\\s*(半)?\\s*(?:小时|钟头)");

    /** 半小时 */
    private static final Pattern HALF_HOUR = Pattern.compile("半\\s*个?\\s*小时");

    /** 周几 */
    private static final Pattern WEEKDAY = Pattern.compile("(?:周|星期|礼拜)([一二三四五六日天])");

    private static final String[] PERIOD_AFTERNOON = {"下午", "傍晚", "晚上", "夜里", "晚间"};

    public ParsedIntent parse(String text) {
        ParsedIntent intent = new ParsedIntent();
        if (text == null || text.isBlank()) {
            return intent;
        }
        String t = text.trim();
        intent.setRawText(t);

        LocalDate today = LocalDate.now();
        LocalDate date = parseDate(t, today);
        if (date != null) {
            intent.setDate(date);
            intent.setExplicitDate(true);
        }

        LocalTime start = parseStartTime(t);
        if (start != null) {
            intent.setStartTime(start);
        }

        intent.setDurationMinutes(parseDurationMinutes(t));
        int rangeMinutes = parseRangeDuration(t);
        if (rangeMinutes > 0) {
            intent.setDurationMinutes(rangeMinutes);
        }
        intent.setType(classify(t));

        // 只说了「明天」没说几点：不算可执行的预约意图
        if (intent.getType() == ParsedIntent.Type.BOOK && intent.getStartTime() == null) {
            intent.setType(ParsedIntent.Type.RULE_QA);
        }

        // 没出现「约」字但带了时间 + 实验室（如「明天晚上七点半 B201 两小时」），按预约处理
        if (intent.getType() == ParsedIntent.Type.UNKNOWN && intent.getStartTime() != null
                && (t.contains("实验室") || t.matches(".*[A-Za-z]\\d{2,3}.*"))) {
            intent.setType(ParsedIntent.Type.BOOK);
        }
        return intent;
    }

    private ParsedIntent.Type classify(String text) {
        if (text.contains("取消") || text.contains("撤销")) {
            return ParsedIntent.Type.UNKNOWN;
        }
        if (containsAny(text, "预约", "约", "预定", "订", "申请", "占个")) {
            return ParsedIntent.Type.BOOK;
        }
        if (containsAny(text, "有没有空", "有空", "空闲", "能用", "可用", "被占", "还有位置")) {
            return ParsedIntent.Type.CHECK_AVAILABILITY;
        }
        if (containsAny(text, "怎么", "如何", "规则", "规定", "要求", "需要", "几点", "开放", "多久",
                "提前", "设备", "能带", "注意", "违规", "流程", "材料", "审批", "签到", "报告")) {
            return ParsedIntent.Type.RULE_QA;
        }
        return ParsedIntent.Type.UNKNOWN;
    }

    // ------------------------------------------------------------------
    // 日期
    // ------------------------------------------------------------------

    LocalDate parseDate(String text, LocalDate today) {
        if (text.contains("大后天")) {
            return today.plusDays(3);
        }
        if (text.contains("后天")) {
            return today.plusDays(2);
        }
        if (text.contains("明天") || text.contains("明日")) {
            return today.plusDays(1);
        }
        if (text.contains("今天") || text.contains("今日")) {
            return today;
        }
        Matcher m = WEEKDAY.matcher(text);
        if (m.find()) {
            int target = dayOfWeekValue(m.group(1));
            if (target > 0) {
                int delta = (target - today.getDayOfWeek().getValue() + 7) % 7;
                if (delta == 0) {
                    delta = 7;
                }
                if (text.contains("下周")) {
                    delta += 7;
                }
                return today.plusDays(delta);
            }
        }
        return null;
    }

    private int dayOfWeekValue(String ch) {
        return switch (ch) {
            case "一" -> 1;
            case "二" -> 2;
            case "三" -> 3;
            case "四" -> 4;
            case "五" -> 5;
            case "六" -> 6;
            case "日", "天" -> 7;
            default -> -1;
        };
    }

    // ------------------------------------------------------------------
    // 时间
    // ------------------------------------------------------------------

    LocalTime parseStartTime(String text) {
        Matcher range = TIME_RANGE.matcher(text);
        if (range.find()) {
            int hour = Integer.parseInt(range.group(1));
            int minute = Integer.parseInt(range.group(2));
            return toLocalTime(applyPeriod(hour, text), minute);
        }

        Matcher single = SINGLE_TIME.matcher(text);
        while (single.find()) {
            String hourToken = single.group(1);
            int hour = cnToInt(hourToken);
            if (hour < 0 || hour > 23) {
                continue;
            }
            int minute = 0;
            String minuteToken = single.group(2);
            if (minuteToken != null) {
                if ("半".equals(minuteToken)) {
                    minute = 30;
                } else if ("一刻".equals(minuteToken)) {
                    minute = 15;
                } else if ("三刻".equals(minuteToken)) {
                    minute = 45;
                } else {
                    minute = Integer.parseInt(minuteToken);
                }
            }
            if (minute > 59) {
                continue;
            }
            return toLocalTime(applyPeriod(hour, text), minute);
        }
        return null;
    }

    /**
     * 「两点」既可能是凌晨 2 点也可能是下午 2 点。
     *
     * <p>实验室开放时段是 08:00–21:00，所以：</p>
     * <ul>
     *   <li>句中带「下午/晚上」→ 小于 12 的一般加 12；</li>
     *   <li>没有任何时段词且小时落在 1–7 → 按下午理解（加 12），
     *       这是产品上的默认约定，避免用户说「两点」时被解析成凌晨。</li>
     * </ul>
     */
    private int applyPeriod(int hour, String text) {
        boolean afternoon = containsAny(text, PERIOD_AFTERNOON);
        if (afternoon && hour < 12) {
            return hour + 12;
        }
        if (text.contains("中午")) {
            return hour < 7 ? hour + 12 : hour;
        }
        if (!afternoon && hour >= 1 && hour <= 7) {
            return hour + 12;
        }
        return hour;
    }

    private LocalTime toLocalTime(int hour, int minute) {
        int h = Math.floorMod(hour, 24);
        return LocalTime.of(h, minute);
    }

    // ------------------------------------------------------------------
    // 时长
    // ------------------------------------------------------------------

    int parseDurationMinutes(String text) {
        Matcher m = DURATION.matcher(text);
        if (m.find()) {
            int hours = cnToInt(m.group(1));
            if (hours > 0) {
                int minutes = hours * 60;
                if (m.group(2) != null) {
                    minutes += 30;
                }
                return minutes;
            }
        }
        if (HALF_HOUR.matcher(text).find()) {
            return 30;
        }
        return 120;
    }

    /**
     * 形如「14:00-16:00」时，时长由区间决定，优先于「两小时」这类文字描述。
     *
     * @return 区间分钟数；未命中或区间非法返回 -1
     */
    int parseRangeDuration(String text) {
        Matcher m = TIME_RANGE.matcher(text);
        if (!m.find()) {
            return -1;
        }
        LocalTime start = LocalTime.of(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)));
        LocalTime end = LocalTime.of(Integer.parseInt(m.group(3)), Integer.parseInt(m.group(4)));
        long minutes = Duration.between(start, end).toMinutes();
        return minutes > 0 ? (int) minutes : -1;
    }

    // ------------------------------------------------------------------
    // 工具
    // ------------------------------------------------------------------

    int cnToInt(String token) {
        if (token == null || token.isEmpty()) {
            return -1;
        }
        if (token.chars().allMatch(Character::isDigit)) {
            return Integer.parseInt(token);
        }
        int tenIndex = token.indexOf('十');
        if (tenIndex >= 0) {
            int tens = tenIndex == 0 ? 1 : digitValue(token.charAt(0));
            int ones = tenIndex == token.length() - 1 ? 0 : digitValue(token.charAt(tenIndex + 1));
            if (tens < 0 || ones < 0) {
                return -1;
            }
            return tens * 10 + ones;
        }
        return digitValue(token.charAt(0));
    }

    private int digitValue(char ch) {
        return switch (ch) {
            case '零' -> 0;
            case '一' -> 1;
            case '二', '两' -> 2;
            case '三' -> 3;
            case '四' -> 4;
            case '五' -> 5;
            case '六' -> 6;
            case '七' -> 7;
            case '八' -> 8;
            case '九' -> 9;
            default -> -1;
        };
    }

    private boolean containsAny(String text, String... words) {
        for (String w : words) {
            if (text.contains(w)) {
                return true;
            }
        }
        return false;
    }

    /** 供上层判断用：今天已经过去的时间点 */
    public LocalDate resolveDefaultDate(ParsedIntent intent) {
        if (intent.getDate() != null) {
            return intent.getDate();
        }
        LocalTime start = intent.getStartTime();
        LocalDate today = LocalDate.now();
        if (start != null && start.isAfter(LocalTime.now())) {
            return today;
        }
        return today.plusDays(1);
    }
}
