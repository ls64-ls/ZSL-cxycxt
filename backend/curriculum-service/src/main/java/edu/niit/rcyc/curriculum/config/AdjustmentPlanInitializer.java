package edu.niit.rcyc.curriculum.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * 启动时幂等创建 adjustment_plan_item 表。
 */
@Component
public class AdjustmentPlanInitializer implements ApplicationRunner {

    private static final String CREATE_TABLE_SQL = "CREATE TABLE IF NOT EXISTS adjustment_plan_item ("
            + "id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',"
            + "plan_year INT NOT NULL COMMENT '计划年度',"
            + "suggestion_no VARCHAR(32) NOT NULL COMMENT '建议编号',"
            + "category VARCHAR(16) NOT NULL COMMENT 'DIRECTION/COURSE/SKILL',"
            + "priority VARCHAR(16) NOT NULL COMMENT 'HIGH/MEDIUM/LOW',"
            + "title VARCHAR(200) NOT NULL COMMENT '建议标题',"
            + "basis VARCHAR(1000) NOT NULL COMMENT '建议依据',"
            + "metrics VARCHAR(500) DEFAULT NULL COMMENT '指标 JSON',"
            + "owner_unit VARCHAR(200) DEFAULT NULL COMMENT '责任单位',"
            + "impact_scope VARCHAR(200) DEFAULT NULL COMMENT '影响范围',"
            + "status VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/ADOPTED',"
            + "adopted_by VARCHAR(64) DEFAULT NULL COMMENT '采纳人',"
            + "adopted_at DATETIME DEFAULT NULL COMMENT '采纳时间',"
            + "generated_at DATETIME NOT NULL COMMENT '生成时间',"
            + "created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,"
            + "updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,"
            + "PRIMARY KEY (id),"
            + "UNIQUE KEY uk_plan_suggestion (plan_year, suggestion_no)"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='专业动态调整建议'";

    private final JdbcTemplate jdbcTemplate;

    public AdjustmentPlanInitializer(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        jdbcTemplate.execute(CREATE_TABLE_SQL);
    }
}
