package com.itheima.ai;

import com.itheima.dto.ReservationDTO;
import com.itheima.entity.Lab;
import com.itheima.service.LabReservationService;
import com.itheima.service.LabService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 实验室智能助手：把一句话变成「预约动作」或「知识库答案」。
 *
 * <p>处理链路：</p>
 * <pre>
 * 用户输入
 *   ├─ 意图解析（IntentParser：规则式，离线可用）
 *   ├─ 预约/查空      → 实验室匹配 + 时段冲突校验（复用 LabReservationService）→ 结构化结果
 *   └─ 知识问答       → BM25 召回规则片段 → 配置了大模型则生成答案，否则抽取式回答
 * </pre>
 *
 * <p>「大模型可选」是刻意设计：没配 API Key 时功能完整可用，
 * 配了之后只把回答措辞从"检索原文"提升为"自然语言生成"，不影响业务正确性。</p>
 */
@Service
public class AiAssistantService {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    private static final String[] WEEKDAYS = {"周一", "周二", "周三", "周四", "周五", "周六", "周日"};

    /** 实验室开放时间：08:00–21:00，12:00–14:00 午间闭馆 */
    private static final LocalTime OPEN_TIME = LocalTime.of(8, 0);
    private static final LocalTime CLOSE_TIME = LocalTime.of(21, 0);
    private static final LocalTime LUNCH_START = LocalTime.of(12, 0);
    private static final LocalTime LUNCH_END = LocalTime.of(14, 0);

    /** 标准时段（与前端时段卡片一致） */
    private static final LocalTime[][] STANDARD_SLOTS = {
            {LocalTime.of(8, 0), LocalTime.of(10, 0)},
            {LocalTime.of(10, 0), LocalTime.of(12, 0)},
            {LocalTime.of(14, 0), LocalTime.of(16, 0)},
            {LocalTime.of(16, 0), LocalTime.of(18, 0)},
            {LocalTime.of(19, 0), LocalTime.of(21, 0)}
    };

    /** 实验室名称里的类别词，用于「我想约电子实验室」这种不带编号的说法 */
    private static final String[] LAB_KEYWORDS = {"电子", "计算机", "嵌入式", "网络", "物理", "化学", "机器人", "通信"};

    private static final Pattern LATIN_TOKEN = Pattern.compile("[a-z0-9]{3,}");

    private static final String SYSTEM_PROMPT = """
            你是高校实验室预约系统的助手。请严格依据提供的「参考资料」回答，不要编造资料中不存在的规则、时间或价格。
            如果资料不足以回答，直接说明"资料里没有提到，建议联系实验室管理员"，不要臆测。
            回答用简体中文，控制在 120 字以内，可以用分号分隔要点。""";

    private final IntentParser intentParser;
    private final KnowledgeBase knowledgeBase;
    private final LlmClient llmClient;
    private final LabService labService;
    private final LabReservationService reservationService;
    private final AiProperties properties;

    public AiAssistantService(IntentParser intentParser,
                              KnowledgeBase knowledgeBase,
                              LlmClient llmClient,
                              LabService labService,
                              LabReservationService reservationService,
                              AiProperties properties) {
        this.intentParser = intentParser;
        this.knowledgeBase = knowledgeBase;
        this.llmClient = llmClient;
        this.labService = labService;
        this.reservationService = reservationService;
        this.properties = properties;
    }

    public AiChatResponse chat(AiChatRequest request, Long userId, String userName, Integer userType) {
        AiChatResponse response = new AiChatResponse();
        String message = request.getMessage() == null ? "" : request.getMessage().trim();
        if (message.isEmpty()) {
            response.setIntent(ParsedIntent.Type.UNKNOWN.name());
            response.setAnswer(helpText());
            return response;
        }

        ParsedIntent intent = intentParser.parse(message);
        response.setIntent(intent.getType().name());

        switch (intent.getType()) {
            case BOOK, CHECK_AVAILABILITY -> handleReservation(intent, request, response, userId, userName, userType);
            case RULE_QA -> handleQuestion(message, response);
            default -> handleFallback(message, response);
        }
        return response;
    }

    public Map<String, Object> health() {
        return Map.of(
                "llmConfigured", llmClient.available(),
                "knowledgeChunks", knowledgeBase.size(),
                "model", llmClient.available() ? properties.getModel() : "本地规则检索");
    }

    // ------------------------------------------------------------------
    // 预约类
    // ------------------------------------------------------------------

    private void handleReservation(ParsedIntent intent, AiChatRequest request, AiChatResponse response,
                                   Long userId, String userName, Integer userType) {
        LocalTime start = intent.getStartTime();
        if (start == null) {
            response.setAnswer("可以帮你约，但还缺时间。试着说「明天下午两点，B203，两小时」这样的句子。");
            return;
        }

        Lab lab = matchLab(intent.getRawText());
        if (lab == null) {
            response.setAnswer("没听出是哪间实验室。目前可预约的有：" + labNames() + "。可以说「计算机实验室 B203」这种带编号的说法。");
            return;
        }

        LocalDate date = intentParser.resolveDefaultDate(intent);
        LocalTime end = start.plusMinutes(intent.getDurationMinutes());
        if (!end.isAfter(start)) {
            response.setAnswer("结束时间不能早于开始时间，换个时长试试。");
            return;
        }

        String openHoursError = validateOpenHours(start, end);
        if (openHoursError != null) {
            response.setAnswer(openHoursError);
            return;
        }

        boolean free = reservationService.checkLabAvailable(lab.getId(), date, start, end, null);

        if (free) {
            if (Boolean.TRUE.equals(request.getConfirm())) {
                submit(userId, userName, userType, lab, date, start, end, intent.getRawText(), response);
            } else {
                boolean bookIntent = intent.getType() == ParsedIntent.Type.BOOK;
                response.setAnswer(lab.getLabName() + " 在 " + formatDate(date) + " " + format(start) + "-" + format(end)
                        + " 目前空闲，可以预约。" + (bookIntent ? "确认的话回复「确认预约」，我来提交并等待管理员审批。" : ""));
                if (bookIntent) {
                    response.getAction().put("type", "CONFIRM_BOOKING");
                    response.getAction().put("labId", lab.getId());
                    response.getAction().put("labName", lab.getLabName());
                    response.getAction().put("date", date.toString());
                    response.getAction().put("startTime", format(start));
                    response.getAction().put("endTime", format(end));
                }
            }
            return;
        }

        List<String> alternatives = freeSlots(lab, date);
        if (alternatives.isEmpty()) {
            response.setAnswer(lab.getLabName() + " 在 " + formatDate(date) + " " + format(start) + "-" + format(end)
                    + " 已被占用，当天该实验室已没有整段空闲，建议换一天或换一间实验室。");
        } else {
            response.setAnswer(lab.getLabName() + " 在 " + formatDate(date) + " " + format(start) + "-" + format(end)
                    + " 已被占用。当天还有这些时段可约：" + String.join("、", alternatives) + "。");
        }
    }

    private void submit(Long userId, String userName, Integer userType, Lab lab,
                        LocalDate date, LocalTime start, LocalTime end, String rawText, AiChatResponse response) {
        ReservationDTO dto = new ReservationDTO();
        dto.setLabId(lab.getId());
        dto.setReservationDate(date);
        dto.setStartTime(LocalDateTime.of(date, start));
        dto.setEndTime(LocalDateTime.of(date, end));
        dto.setPurpose(truncate(rawText, 90));
        try {
            reservationService.submitReservation(userId, userName, dto, userType);
            response.setAnswer("已提交：" + lab.getLabName() + " " + formatDate(date) + " " + format(start) + "-" + format(end)
                    + "，正在等待管理员审批，可在「我的预约」查看状态。");
            response.getAction().put("type", "SUBMITTED");
            response.getAction().put("labName", lab.getLabName());
        } catch (Exception e) {
            response.setAnswer("提交没成功：" + e.getMessage());
            response.getAction().put("type", "SUBMIT_FAILED");
        }
    }

    /**
     * 开放时间校验。
     *
     * <p>不校验的话，「晚上七点半约两小时」会被算成 19:30–21:30，
     * 直接超出 21:00 闭馆时间——这是规则式解析最容易露馅的地方。</p>
     */
    private String validateOpenHours(LocalTime start, LocalTime end) {
        if (start.isBefore(OPEN_TIME) || end.isAfter(CLOSE_TIME)) {
            return "这个时段超出实验室开放时间（" + format(OPEN_TIME) + "–" + format(CLOSE_TIME)
                    + "，12:00–14:00 午间闭馆），请调整开始时间或时长。";
        }
        if (start.isBefore(LUNCH_END) && end.isAfter(LUNCH_START)) {
            return "12:00–14:00 是午间闭馆时段，不能预约，建议改到上午或下午的整段时段。";
        }
        return null;
    }

    private List<String> freeSlots(Lab lab, LocalDate date) {
        List<String> slots = new ArrayList<>();
        for (LocalTime[] slot : STANDARD_SLOTS) {
            if (reservationService.checkLabAvailable(lab.getId(), date, slot[0], slot[1], null)) {
                slots.add(format(slot[0]) + "-" + format(slot[1]));
            }
        }
        return slots;
    }

    private Lab matchLab(String text) {
        String normalizedText = normalize(text);
        List<Lab> labs = availableLabs();
        if (labs.isEmpty()) {
            return null;
        }

        for (Lab lab : labs) {
            if (StringUtils.hasText(lab.getLabName()) && normalizedText.contains(normalize(lab.getLabName()))) {
                return lab;
            }
            if (StringUtils.hasText(lab.getLocation()) && normalizedText.contains(normalize(lab.getLocation()))) {
                return lab;
            }
        }

        // 只提到编号：B203 / A101
        Matcher matcher = LATIN_TOKEN.matcher(normalizedText);
        while (matcher.find()) {
            String token = matcher.group();
            for (Lab lab : labs) {
                if (normalize(lab.getLabName()).contains(token)
                        || (lab.getLocation() != null && normalize(lab.getLocation()).contains(token))) {
                    return lab;
                }
            }
        }

        // 只提到类别：电子 / 计算机
        for (String keyword : LAB_KEYWORDS) {
            if (!normalizedText.contains(keyword)) {
                continue;
            }
            List<Lab> matched = labs.stream()
                    .filter(lab -> lab.getLabName() != null && lab.getLabName().contains(keyword))
                    .toList();
            if (matched.size() == 1) {
                return matched.get(0);
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // 问答类
    // ------------------------------------------------------------------

    private void handleQuestion(String message, AiChatResponse response) {
        List<Bm25Index.Hit> hits = knowledgeBase.search(message, properties.getTopK());
        if (hits.isEmpty()) {
            // 规则库没召回：有大模型就让它按约束回答（资料为空，它会说明并建议找管理员），
            // 没有就直说没找到——两种情况都不编造。
            Optional<String> generated = llmClient.chat(SYSTEM_PROMPT, "参考资料为空。问题：" + message);
            if (generated.isPresent()) {
                response.setAnswer(generated.get());
                response.setUsedLlm(true);
                return;
            }
            response.setAnswer("这个问题在实验室规则库里没找到对应内容，建议直接联系实验室管理员确认。");
            return;
        }

        Set<String> sources = new LinkedHashSet<>();
        List<String> contexts = new ArrayList<>();
        for (Bm25Index.Hit hit : hits) {
            sources.add(hit.document().source());
            contexts.add("【" + hit.document().source() + "】" + hit.document().text());
        }
        response.setSources(new ArrayList<>(sources));

        Optional<String> generated = llmClient.chat(SYSTEM_PROMPT,
                "参考资料：\n" + String.join("\n", contexts) + "\n\n问题：" + message);
        if (generated.isPresent()) {
            response.setAnswer(generated.get());
            response.setUsedLlm(true);
            return;
        }
        // 区分「没配大模型」与「配了但调用失败」，避免给出误导性的降级提示
        String prefix = llmClient.available()
                ? "（大模型暂时不可用，已降级为规则库检索）"
                : "（未配置大模型，以下是规则库检索到的原文）";
        response.setAnswer(prefix + "\n" + hits.get(0).document().text());
    }

    private void handleFallback(String message, AiChatResponse response) {
        Optional<String> generated = llmClient.chat(SYSTEM_PROMPT, "问题：" + message);
        if (generated.isPresent()) {
            response.setAnswer(generated.get());
            response.setUsedLlm(true);
            return;
        }
        response.setAnswer(helpText());
    }

    private String helpText() {
        return """
                我可以做三件事：
                1）预约：说「明天下午两点，B203，两小时」，我帮你核对时段并提交（提交前会让你确认）；
                2）查空闲：说「明天下午 B203 有没有空」，我查当天可约时段；
                3）问规则：说「预约要提前多久」「签到能提前几分钟」，我从实验室规则库回答。""";
    }

    // ------------------------------------------------------------------
    // 工具
    // ------------------------------------------------------------------

    private List<Lab> availableLabs() {
        try {
            List<Lab> labs = labService.list();
            return labs.stream().filter(lab -> lab.getStatus() == null || lab.getStatus() == 1).toList();
        } catch (Exception e) {
            return List.of();
        }
    }

    private String labNames() {
        List<String> names = availableLabs().stream()
                .map(Lab::getLabName)
                .filter(StringUtils::hasText)
                .limit(5)
                .toList();
        return names.isEmpty() ? "（暂无实验室数据）" : String.join("、", names);
    }

    private String formatDate(LocalDate date) {
        return date.getMonthValue() + "月" + date.getDayOfMonth() + "日（" + WEEKDAYS[date.getDayOfWeek().getValue() - 1] + "）";
    }

    private String format(LocalTime time) {
        return time.format(TIME_FORMAT);
    }

    private String normalize(String text) {
        return text == null ? "" : text.toLowerCase().replaceAll("\\s+", "");
    }

    private String truncate(String text, int max) {
        if (text == null) {
            return "";
        }
        return text.length() <= max ? text : text.substring(0, max);
    }
}
