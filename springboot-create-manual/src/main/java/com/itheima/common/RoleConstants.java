package com.itheima.common;

import java.util.HashMap;
import java.util.Map;

public class RoleConstants {
    public static final String ADMIN = "ADMIN";
    public static final String TEACHER = "TEACHER";
    public static final String STUDENT = "STUDENT";
    public static final String SCAN_ADMIN = "SCAN_ADMIN";

    public static final Map<Integer, String> RESERVATION_STATUS = new HashMap<>();
    static {
        RESERVATION_STATUS.put(0, "待审批");
        RESERVATION_STATUS.put(1, "已批准");
        RESERVATION_STATUS.put(2, "已退回");
        RESERVATION_STATUS.put(3, "已完成");
        RESERVATION_STATUS.put(4, "已取消");
    }
}
