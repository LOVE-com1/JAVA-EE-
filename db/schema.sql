-- ============================================================
-- 班级成绩管理系统 —— 一键建库脚本（MySQL 5.7+ / 8.0+）
--
-- 执行（命令行）：
--   mysql -u root -p --default-character-set=utf8mb4 < db/schema.sql
-- 执行（Navicat / Workbench）：直接打开本文件，全部运行即可
--
-- 脚本幂等：可重复执行。score 表结构与索引以本脚本为准。
-- ============================================================

CREATE DATABASE IF NOT EXISTS grade_db
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_general_ci;

USE grade_db;

-- ------------------------------------------------------------
-- 1. 成绩表 score
--    一个学生的一门科目只有一条记录，重复录入靠唯一索引判定后更新
-- ------------------------------------------------------------
DROP TABLE IF EXISTS score;
CREATE TABLE score (
    id           INT          NOT NULL AUTO_INCREMENT COMMENT '主键',
    student_id   VARCHAR(20)  NOT NULL                COMMENT '学号',
    student_name VARCHAR(50)  NOT NULL                COMMENT '姓名',
    subject      VARCHAR(50)  NOT NULL                COMMENT '科目',
    score        DECIMAL(5,2) NOT NULL                COMMENT '成绩(0~100)',
    input_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '录入时间',
    PRIMARY KEY (id),
    -- 同一学生同一科目唯一：既是业务约束，也是 INSERT ... ON DUPLICATE KEY UPDATE 的依据
    UNIQUE KEY uk_student_subject (student_id, subject),
    -- 按科目统计（各科平均分、及格率）走这个索引
    KEY idx_subject (subject),
    -- 按成绩排序 / 分数段分布走这个索引
    KEY idx_score (score),
    -- 说明：学号查询使用 uk_student_subject 的最左前缀，不再重复建 idx_student_id
    CONSTRAINT ck_score_range CHECK (score >= 0 AND score <= 100)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COMMENT = '学生成绩表';

-- ------------------------------------------------------------
-- 2. 操作日志表 audit_log（安全审计 / 事后追溯）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS audit_log;
CREATE TABLE audit_log (
    id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    actor      VARCHAR(50)  NOT NULL DEFAULT ''      COMMENT '操作账号（教师账号或学号）',
    role       VARCHAR(20)  NOT NULL DEFAULT ''      COMMENT '角色：TEACHER / STUDENT',
    action     VARCHAR(50)  NOT NULL DEFAULT ''      COMMENT '操作类型：登录成功 / 登录失败 / 保存成绩 / 删除成绩 / 导出成绩 ...',
    detail     VARCHAR(255) NOT NULL DEFAULT ''      COMMENT '操作详情',
    ip         VARCHAR(50)  NOT NULL DEFAULT ''      COMMENT '来源 IP',
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发生时间',
    PRIMARY KEY (id),
    -- 日志页按时间倒序取最近 N 条
    KEY idx_created_at (created_at),
    -- 按账号追踪某个人的操作
    KEY idx_actor (actor)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COMMENT = '操作日志表';

-- ------------------------------------------------------------
-- 3. 初始化数据（4 名学生 × 3 门科目，便于演示统计与导出）
-- ------------------------------------------------------------
INSERT INTO score (student_id, student_name, subject, score) VALUES
('2024001', '张三', '语文', 88),
('2024001', '张三', '数学', 92),
('2024001', '张三', '英语', 76),
('2024002', '李四', '语文', 65),
('2024002', '李四', '数学', 58),
('2024002', '李四', '英语', 82),
('2024003', '王五', '语文', 90),
('2024003', '王五', '数学', 85),
('2024003', '王五', '英语', 88),
('2024004', '赵六', '语文', 52),
('2024004', '赵六', '数学', 61),
('2024004', '赵六', '英语', 45);

-- 确认结果
SELECT COUNT(*) AS score_rows FROM score;
SELECT COUNT(*) AS audit_rows FROM audit_log;
