-- ============================================================
-- 升级脚本 v1.0 -> v1.1
-- 适用场景：已经跑过旧版 sql/grade_db.sql、库中已有成绩数据，不能重建库时执行
--
-- 内容：
--   1. 给 score 补唯一索引 uk_student_subject（新版「原子 upsert」依赖它）
--   2. 给 score 补 idx_subject / idx_score
--   3. 新建 audit_log 操作日志表
--
-- 执行：mysql -u root -p --default-character-set=utf8mb4 grade_db < db/upgrade_v1.1.sql
-- ============================================================

USE grade_db;

-- 1. 先去重：同一学生同一科目保留最新一条（id 最大），否则加唯一索引会失败
DELETE s1 FROM score s1
    JOIN score s2
      ON s1.student_id = s2.student_id
     AND s1.subject = s2.subject
     AND s1.id < s2.id;

-- 2. 补索引（已存在则跳过，MySQL 不支持 IF NOT EXISTS，执行报 1061 可忽略）
ALTER TABLE score ADD UNIQUE KEY uk_student_subject (student_id, subject);
ALTER TABLE score ADD KEY idx_subject (subject);
ALTER TABLE score ADD KEY idx_score (score);

-- 3. 操作日志表
CREATE TABLE IF NOT EXISTS audit_log (
    id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    actor      VARCHAR(50)  NOT NULL DEFAULT ''      COMMENT '操作账号',
    role       VARCHAR(20)  NOT NULL DEFAULT ''      COMMENT '角色：TEACHER / STUDENT',
    action     VARCHAR(50)  NOT NULL DEFAULT ''      COMMENT '操作类型',
    detail     VARCHAR(255) NOT NULL DEFAULT ''      COMMENT '操作详情',
    ip         VARCHAR(50)  NOT NULL DEFAULT ''      COMMENT '来源 IP',
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发生时间',
    PRIMARY KEY (id),
    KEY idx_created_at (created_at),
    KEY idx_actor (actor)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '操作日志表';

SELECT 'upgrade_v1.1 完成' AS result;
