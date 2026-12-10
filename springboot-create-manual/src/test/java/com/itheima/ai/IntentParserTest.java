package com.itheima.ai;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 意图解析的边界用例。
 *
 * <p>不启动 Spring 上下文，纯对象测试——解析是 AI 模块里最容易出错的一环，
 * 单独测能保证「明天下午两点」这类口语不会被解析成凌晨两点。</p>
 */
@DisplayName("自然语言预约意图解析")
class IntentParserTest {

    private final IntentParser parser = new IntentParser();

    @Test
    @DisplayName("口语：明天下午两点约 B203 两小时")
    void parsesColloquialBooking() {
        ParsedIntent intent = parser.parse("明天下午两点约B203两小时做实验");

        assertEquals(ParsedIntent.Type.BOOK, intent.getType());
        assertEquals(LocalDate.now().plusDays(1), intent.getDate());
        assertEquals(LocalTime.of(14, 0), intent.getStartTime());
        assertEquals(120, intent.getDurationMinutes());
    }

    @Test
    @DisplayName("显式区间：今天 14:00-16:00")
    void parsesExplicitRange() {
        ParsedIntent intent = parser.parse("今天14:00-16:00能不能约A101");

        assertEquals(ParsedIntent.Type.BOOK, intent.getType());
        assertEquals(LocalDate.now(), intent.getDate());
        assertEquals(LocalTime.of(14, 0), intent.getStartTime());
        assertEquals(120, intent.getDurationMinutes());
    }

    @Test
    @DisplayName("中文时长：一个半小时 = 90 分钟")
    void parsesChineseDuration() {
        ParsedIntent intent = parser.parse("后天上午10点，电子实验室，一个半小时");

        assertEquals(LocalDate.now().plusDays(2), intent.getDate());
        assertEquals(LocalTime.of(10, 0), intent.getStartTime());
        assertEquals(90, intent.getDurationMinutes());
    }

    @Test
    @DisplayName("只说「两点」按下午理解，避免解析成凌晨")
    void bareHourFallsBackToAfternoon() {
        ParsedIntent intent = parser.parse("周三两点");

        assertEquals(LocalTime.of(14, 0), intent.getStartTime());
        assertEquals(java.time.DayOfWeek.WEDNESDAY, intent.getDate().getDayOfWeek());
    }

    @Test
    @DisplayName("晚上七点半 → 19:30，且识别为查空闲")
    void parsesEveningHalfHour() {
        ParsedIntent intent = parser.parse("晚上七点半计算机实验室有没有空");

        assertEquals(ParsedIntent.Type.CHECK_AVAILABILITY, intent.getType());
        assertEquals(LocalTime.of(19, 30), intent.getStartTime());
    }

    @Test
    @DisplayName("规则类问题不进预约流程")
    void classifiesRuleQuestion() {
        ParsedIntent intent = parser.parse("预约要提前多久");

        assertEquals(ParsedIntent.Type.RULE_QA, intent.getType());
    }

    @Test
    @DisplayName("没写「约」但有时间和实验室，也按预约处理")
    void implicitBookingWithoutKeyword() {
        ParsedIntent intent = parser.parse("明天晚上七点半 B201 两小时");

        assertEquals(ParsedIntent.Type.BOOK, intent.getType());
        assertEquals(LocalTime.of(19, 30), intent.getStartTime());
    }

    @Test
    @DisplayName("实验室编号紧挨中文数字时，时长不能被吞成半小时")
    void durationAfterLabCode() {
        ParsedIntent intent = parser.parse("明天下午三点约B202一个半小时");

        assertEquals(LocalTime.of(15, 0), intent.getStartTime());
        assertEquals(90, intent.getDurationMinutes(), "「一个半小时」应为 90 分钟");
    }

    @Test
    @DisplayName("半小时")
    void parsesHalfHour() {
        assertEquals(30, parser.parse("明天上午九点约实验室半小时").getDurationMinutes());
    }

    @Test
    @DisplayName("中文数字转换")
    void convertsChineseNumbers() {
        assertEquals(2, parser.cnToInt("两"));
        assertEquals(11, parser.cnToInt("十一"));
        assertEquals(23, parser.cnToInt("二十三"));
        assertEquals(10, parser.cnToInt("十"));
        assertEquals(15, parser.cnToInt("15"));
    }
}
