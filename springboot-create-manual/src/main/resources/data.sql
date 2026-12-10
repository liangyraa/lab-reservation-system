-- =====================================================================
--  演示数据（可重复执行）
--  用法：mysql -uroot -p lab_reservation_db < src/main/resources/data.sql
--  说明：INSERT IGNORE 依赖唯一键（用户名 / 班级名）实现幂等，重复执行不会报错
-- =====================================================================

-- 管理员：admin / admin123（角色 ADMIN）、scanner / 123456（角色 SCAN_ADMIN，仅用于扫码核验）
INSERT IGNORE INTO `admin` (`id`, `username`, `password`, `name`, `phone`, `email`, `status`, `role`) VALUES
    (1, 'admin', 'admin123', '系统管理员', '13800000000', 'admin@lab.edu.cn', 1, 'ADMIN'),
    (2, 'scanner', '123456', '扫码管理员', '13800000001', 'scanner@lab.edu.cn', 1, 'SCAN_ADMIN');

-- 教师：t001 / 123456
INSERT IGNORE INTO `teacher` (`id`, `username`, `password`, `name`, `phone`, `email`, `status`) VALUES
    (1, 't001', '123456', '张伟', '13900000001', 'zhangwei@lab.edu.cn', 1);

-- 学生：s001 / 123456、s002 / 123456
INSERT IGNORE INTO `student` (`id`, `username`, `password`, `name`, `phone`, `email`, `class_name`, `status`) VALUES
    (1, 's001', '123456', '李明', '13700000001', 'liming@stu.edu.cn', '计算机2101', 1),
    (2, 's002', '123456', '王芳', '13700000002', 'wangfang@stu.edu.cn', '计算机2101', 1);

-- 班级
INSERT IGNORE INTO `class_info` (`class_name`) VALUES ('计算机2101'), ('软件工程2101');

-- 实验室
INSERT IGNORE INTO `lab` (`id`, `lab_name`, `location`, `capacity`, `equipment`, `open_time`, `status`) VALUES
    (1, '电子技术实验室 A101', '工科楼 A101', 40, '示波器、万用表、直流电源', '08:00-21:00', 1),
    (2, '计算机实验室 B203', '工科楼 B203', 60, '台式机 60 台、投影', '08:00-21:00', 1),
    (3, '嵌入式实验室 C305', '工科楼 C305', 30, 'STM32 开发板、逻辑分析仪', '08:00-18:00', 1);

-- 教师授课关系（决定教师可见的班级范围）
INSERT IGNORE INTO `teacher_class_relation` (`id`, `teacher_id`, `class_name`, `semester`, `course_name`) VALUES
    (1, 1, '计算机2101', '2024-2025-1', 'Java 程序设计'),
    (2, 1, '软件工程2101', '2024-2025-1', 'Java 程序设计');

-- 系统配置
INSERT IGNORE INTO `system_config` (`config_key`, `config_value`, `config_desc`) VALUES
    ('school_name', '示例大学', '学校名称');
