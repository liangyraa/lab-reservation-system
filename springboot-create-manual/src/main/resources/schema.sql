-- =====================================================================
--  高校开放实验室预约管理系统 —— 数据库初始化脚本
--  适用：MySQL 8.0+（5.7 亦可，需去掉 utf8mb4_0900_ai_ci 相关的 COLLATE）
--  用法：
--    1) 先建库：CREATE DATABASE lab_reservation_db DEFAULT CHARSET utf8mb4;
--    2) 再执行：mysql -uroot -p lab_reservation_db < src/main/resources/schema.sql
--  脚本使用 CREATE TABLE IF NOT EXISTS，可重复执行，不会破坏已有数据
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. 管理员（含扫码员：role = SCAN_ADMIN）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `admin` (
    `id`          bigint      NOT NULL AUTO_INCREMENT,
    `username`    varchar(30) NOT NULL,
    `password`    varchar(100) NOT NULL COMMENT '演示项目为明文，生产环境应存 BCrypt 摘要',
    `name`        varchar(20) NOT NULL,
    `phone`       varchar(11)  DEFAULT NULL,
    `email`       varchar(50)  DEFAULT NULL,
    `status`      tinyint      DEFAULT '1' COMMENT '1-正常，0-禁用',
    `role`        varchar(20)  DEFAULT 'ADMIN' COMMENT 'ADMIN-管理员，SCAN_ADMIN-扫码员',
    `create_time` datetime     DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_admin_username` (`username`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='管理员表';

-- ---------------------------------------------------------------------
-- 2. 教师
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `teacher` (
    `id`          bigint      NOT NULL AUTO_INCREMENT,
    `username`    varchar(30) NOT NULL,
    `password`    varchar(100) NOT NULL,
    `name`        varchar(20) NOT NULL,
    `phone`       varchar(11)  DEFAULT NULL,
    `email`       varchar(50)  DEFAULT NULL,
    `status`      tinyint      DEFAULT '1' COMMENT '1-正常，0-禁用',
    `create_time` datetime     DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_teacher_username` (`username`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='教师表';

-- ---------------------------------------------------------------------
-- 3. 学生
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `student` (
    `id`          bigint      NOT NULL AUTO_INCREMENT,
    `username`    varchar(30) NOT NULL,
    `password`    varchar(100) NOT NULL,
    `name`        varchar(20) NOT NULL,
    `phone`       varchar(11)  DEFAULT NULL,
    `email`       varchar(50)  DEFAULT NULL,
    `class_name`  varchar(50)  DEFAULT NULL COMMENT '所属班级',
    `status`      tinyint      DEFAULT '1' COMMENT '1-正常，0-禁用',
    `create_time` datetime     DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_student_username` (`username`),
    KEY `idx_student_class` (`class_name`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='学生表';

-- ---------------------------------------------------------------------
-- 4. 班级
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `class_info` (
    `id`         bigint      NOT NULL AUTO_INCREMENT,
    `class_name` varchar(50) NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_class_name` (`class_name`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='班级表';

-- ---------------------------------------------------------------------
-- 5. 教师-班级授课关系（教师只能看到自己班级的任务/报告）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `teacher_class_relation` (
    `id`          bigint      NOT NULL AUTO_INCREMENT,
    `teacher_id`  bigint      NOT NULL COMMENT '教师ID',
    `class_name`  varchar(50) NOT NULL COMMENT '班级名称',
    `semester`    varchar(20)  DEFAULT NULL COMMENT '学期',
    `course_name` varchar(50)  DEFAULT NULL COMMENT '课程名称',
    `create_time` datetime     DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_tcr_teacher` (`teacher_id`),
    CONSTRAINT `fk_tcr_teacher` FOREIGN KEY (`teacher_id`) REFERENCES `teacher` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='教师授课班级关系表';

-- ---------------------------------------------------------------------
-- 6. 实验室
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `lab` (
    `id`          bigint      NOT NULL AUTO_INCREMENT,
    `lab_name`    varchar(50) NOT NULL COMMENT '实验室名称',
    `location`    varchar(100) DEFAULT NULL COMMENT '位置',
    `capacity`    int          DEFAULT NULL COMMENT '容量',
    `equipment`   text COMMENT '设备信息',
    `open_time`   varchar(50)  DEFAULT NULL COMMENT '开放时间',
    `status`      tinyint      DEFAULT '1' COMMENT '0-关闭，1-开放',
    `create_time` datetime     DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='实验室表';

-- ---------------------------------------------------------------------
-- 7. 实验室预约（核心表）
--    status: PENDING 待审批 / APPROVED 已通过 / REJECTED 已驳回 / CANCELLED 已取消
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `lab_reservation` (
    `id`               bigint      NOT NULL AUTO_INCREMENT,
    `user_id`          bigint       DEFAULT NULL COMMENT '预约人ID（student.id 或 teacher.id）',
    `user_type`        tinyint      NOT NULL DEFAULT '1' COMMENT '1-学生，2-教师，0-管理员',
    `lab_id`           bigint      NOT NULL COMMENT '实验室ID',
    `reservation_date` date        NOT NULL COMMENT '预约日期',
    `start_time`       datetime    NOT NULL COMMENT '开始时间',
    `end_time`         datetime    NOT NULL COMMENT '结束时间',
    `purpose`          varchar(200) DEFAULT NULL COMMENT '预约目的',
    `status`           varchar(20)  DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED/CANCELLED',
    `reject_reason`    varchar(200) DEFAULT NULL COMMENT '驳回原因',
    `approver_id`      bigint       DEFAULT NULL COMMENT '审批人ID（admin.id）',
    `approval_time`    datetime     DEFAULT NULL COMMENT '审批时间',
    `create_time`      datetime     DEFAULT CURRENT_TIMESTAMP,
    `update_time`      datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    -- 冲突检测 / 时段查询的联合索引：lab_id + reservation_date + status
    KEY `idx_lab_date_status` (`lab_id`, `reservation_date`, `status`),
    KEY `idx_user` (`user_id`, `user_type`),
    KEY `idx_status` (`status`),
    CONSTRAINT `fk_reservation_lab` FOREIGN KEY (`lab_id`) REFERENCES `lab` (`id`),
    CONSTRAINT `fk_reservation_approver` FOREIGN KEY (`approver_id`) REFERENCES `admin` (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='实验室预约表';

-- ---------------------------------------------------------------------
-- 8. 审批单（PDF/二维码留痕）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `approval_form` (
    `id`             bigint NOT NULL AUTO_INCREMENT,
    `reservation_id` bigint  DEFAULT NULL COMMENT '预约ID',
    `form_number`    varchar(64) DEFAULT NULL COMMENT '审批单编号',
    `qr_code_path`   varchar(255) DEFAULT NULL COMMENT '二维码文件路径',
    `pdf_path`       varchar(255) DEFAULT NULL COMMENT 'PDF 文件路径',
    `status`         tinyint DEFAULT '1',
    `create_time`    datetime DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_form_reservation` (`reservation_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='审批单表';

-- ---------------------------------------------------------------------
-- 9. 实验报告任务（教师按班级发布）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `report_task` (
    `id`           bigint NOT NULL AUTO_INCREMENT,
    `teacher_id`   bigint  DEFAULT NULL COMMENT '教师ID',
    `teacher_name` varchar(100) DEFAULT NULL COMMENT '教师姓名（冗余字段，便于列表展示）',
    `class_name`   varchar(50)  DEFAULT NULL COMMENT '班级名称',
    `title`        varchar(200) DEFAULT NULL COMMENT '任务标题',
    `description`  text COMMENT '任务说明',
    `deadline`     datetime     DEFAULT NULL COMMENT '截止时间',
    `status`       tinyint DEFAULT '0' COMMENT '0-进行中，1-已结束',
    `create_time`  datetime DEFAULT NULL,
    `update_time`  datetime DEFAULT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_task_teacher` (`teacher_id`),
    KEY `idx_task_class` (`class_name`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='实验报告任务表';

-- ---------------------------------------------------------------------
-- 10. 实验报告提交与批改
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `lab_report` (
    `id`           bigint       NOT NULL AUTO_INCREMENT,
    `student_id`   bigint       NOT NULL COMMENT '学生ID',
    `teacher_id`   bigint       NOT NULL COMMENT '指导教师ID',
    `student_class` varchar(100) DEFAULT NULL COMMENT '学生班级',
    `task_id`      bigint        DEFAULT NULL COMMENT '关联任务ID',
    `report_title` varchar(200) NOT NULL COMMENT '报告标题',
    `file_path`    varchar(500) NOT NULL COMMENT '附件路径，多文件以逗号分隔',
    `status`       varchar(20)  DEFAULT 'PENDING' COMMENT 'PENDING-待批改，REVIEWED-已批改',
    `score`        int           DEFAULT NULL COMMENT '分数',
    `comment`      text COMMENT '评语',
    `submit_time`  datetime      DEFAULT NULL,
    `review_time`  datetime      DEFAULT NULL,
    `create_time`  datetime      DEFAULT CURRENT_TIMESTAMP,
    `update_time`  datetime      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_report_student` (`student_id`),
    KEY `idx_report_task` (`task_id`),
    KEY `idx_report_status` (`status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='实验报告表';

-- ---------------------------------------------------------------------
-- 11. IP 白名单（校外访问控制）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `ip_whitelist` (
    `id`          bigint      NOT NULL AUTO_INCREMENT,
    `ip_range`    varchar(50) NOT NULL COMMENT '支持单 IP、CIDR 或 起止IP 区间',
    `description` varchar(100) DEFAULT NULL,
    `status`      tinyint      DEFAULT '1' COMMENT '1-启用，0-停用',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='IP访问白名单';

-- ---------------------------------------------------------------------
-- 12. 系统配置
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `system_config` (
    `id`           bigint       NOT NULL AUTO_INCREMENT,
    `config_key`   varchar(100) NOT NULL COMMENT '配置键',
    `config_value` varchar(500)  DEFAULT NULL COMMENT '配置值',
    `config_desc`  varchar(200)  DEFAULT NULL COMMENT '配置描述',
    `create_time`  datetime      DEFAULT CURRENT_TIMESTAMP,
    `update_time`  datetime      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_config_key` (`config_key`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='系统配置表';
