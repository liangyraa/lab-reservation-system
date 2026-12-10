package com.itheima.ai;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * 一句话解析出的结构化意图。
 */
@Data
public class ParsedIntent {

    public enum Type {
        /** 想预约某个时段 */
        BOOK,
        /** 只问某个时段有没有空 */
        CHECK_AVAILABILITY,
        /** 问规则、开放时间、设备等知识性问题 */
        RULE_QA,
        /** 识别不出来 */
        UNKNOWN
    }

    private Type type = Type.UNKNOWN;

    /** 用户原话，供实验室模糊匹配与兜底使用 */
    private String rawText;

    /** 解析出的日期，可能为 null */
    private LocalDate date;

    /** 解析出的开始时间，可能为 null */
    private LocalTime startTime;

    /** 时长（分钟），默认 120 */
    private int durationMinutes = 120;

    /** 是否在句中明确提到了日期（未提及时由上层决定默认值） */
    private boolean explicitDate;
}
