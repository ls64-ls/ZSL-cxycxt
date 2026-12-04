-- ============================================================
-- 南京工业职业技术大学 产业数据库与人才需求预测系统
-- 四库初始化脚本（MySQL 8.0）
-- ============================================================
SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS user_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
CREATE DATABASE IF NOT EXISTS data_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
CREATE DATABASE IF NOT EXISTS ai_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
CREATE DATABASE IF NOT EXISTS curriculum_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

-- ============================================================
-- 1. user_db
-- ============================================================
USE user_db;

CREATE TABLE IF NOT EXISTS sys_user (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  username VARCHAR(64) NOT NULL COMMENT '登录名',
  password_hash VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码哈希',
  real_name VARCHAR(64) DEFAULT NULL COMMENT '姓名',
  email VARCHAR(128) DEFAULT NULL COMMENT '邮箱',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

CREATE TABLE IF NOT EXISTS sys_role (
  id BIGINT NOT NULL AUTO_INCREMENT,
  role_code VARCHAR(50) NOT NULL COMMENT '角色编码',
  role_name VARCHAR(50) NOT NULL COMMENT '角色名称',
  description VARCHAR(200) DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_code (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

CREATE TABLE IF NOT EXISTS sys_user_role (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  role_id BIGINT NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_role (user_id, role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色表';

CREATE TABLE IF NOT EXISTS sys_audit_log (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT DEFAULT NULL,
  username VARCHAR(64) DEFAULT NULL,
  action VARCHAR(100) NOT NULL COMMENT '操作动作',
  target VARCHAR(200) DEFAULT NULL COMMENT '操作对象',
  result VARCHAR(20) NOT NULL COMMENT 'SUCCESS/FAILED',
  ip VARCHAR(64) DEFAULT NULL,
  detail TEXT,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_audit_created (created_at),
  KEY idx_audit_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志表';

INSERT INTO sys_role (role_code, role_name, description) VALUES
  ('SYS_ADMIN', '系统管理员', '用户与角色维护、参数配置、任务调度、备份恢复，不参与业务数据审批'),
  ('SEC_ADMIN', '安全管理员', '安全策略与权限配置、三员账号管理'),
  ('AUDITOR', '审计员', '查看操作日志、登录审计、导出审计报表（只读）'),
  ('MAJOR_LEADER', '专业负责人', '查看分析预测、审阅专业调整建议、审批课程更新'),
  ('TEACHER', '教师', '查询岗位技能与趋势、下载资源、提交课程更新建议'),
  ('ANALYST', '数据分析员', '采集任务配置、数据质量管理、标签校正、报告编制')
ON DUPLICATE KEY UPDATE role_name = VALUES(role_name), description = VALUES(description);

-- ============================================================
-- 2. data_db
-- ============================================================
USE data_db;

CREATE TABLE IF NOT EXISTS company (
  id BIGINT NOT NULL AUTO_INCREMENT,
  company_name VARCHAR(200) NOT NULL COMMENT '企业名称',
  industry VARCHAR(100) DEFAULT NULL COMMENT '所属行业',
  scale VARCHAR(50) DEFAULT NULL COMMENT '企业规模',
  address VARCHAR(500) DEFAULT NULL COMMENT '企业地址',
  intro TEXT COMMENT '企业简介',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_company_name (company_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='企业表';

CREATE TABLE IF NOT EXISTS job_sample (
  id BIGINT NOT NULL AUTO_INCREMENT,
  job_title VARCHAR(150) NOT NULL COMMENT '岗位名称',
  company_name VARCHAR(200) NOT NULL COMMENT '企业名称',
  company_id BIGINT DEFAULT NULL,
  industry VARCHAR(100) DEFAULT NULL,
  company_scale VARCHAR(50) DEFAULT NULL,
  company_address VARCHAR(500) DEFAULT NULL,
  region VARCHAR(50) NOT NULL DEFAULT '其他' COMMENT '省/直辖市',
  city VARCHAR(50) DEFAULT NULL COMMENT '城市',
  salary_min INT DEFAULT NULL COMMENT '最低月薪(K)',
  salary_max INT DEFAULT NULL COMMENT '最高月薪(K)',
  education VARCHAR(50) DEFAULT NULL COMMENT '学历要求',
  experience VARCHAR(50) DEFAULT NULL COMMENT '经验要求',
  headcount VARCHAR(50) DEFAULT NULL COMMENT '招聘人数',
  job_status VARCHAR(20) DEFAULT NULL COMMENT '职位状态',
  description TEXT COMMENT '职位描述',
  skills_required TEXT COMMENT '技能要求原文',
  source_url VARCHAR(500) DEFAULT NULL COMMENT '原始链接',
  source_channel VARCHAR(30) NOT NULL DEFAULT 'IMPORT' COMMENT 'IMPORT/API/CRAWLER',
  collected_at DATETIME NOT NULL COMMENT '采集/发布时间',
  import_task_id VARCHAR(64) DEFAULT NULL,
  quality_score DECIMAL(5,2) DEFAULT NULL COMMENT '质量评分 0-100',
  data_status TINYINT NOT NULL DEFAULT 0 COMMENT '0未清洗 1已清洗 2已抽取',
  deleted TINYINT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_job_identity (company_name, job_title, collected_at),
  KEY idx_job_region (region),
  KEY idx_job_collected (collected_at),
  KEY idx_job_task (import_task_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='岗位样本表';

CREATE TABLE IF NOT EXISTS data_source_trace (
  id BIGINT NOT NULL AUTO_INCREMENT,
  job_id BIGINT DEFAULT NULL,
  original_url VARCHAR(500) NOT NULL COMMENT '来源网址',
  channel VARCHAR(50) DEFAULT NULL COMMENT '渠道（爬虫/接口/导入）',
  trace_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '入库时间',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_trace_job (job_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据来源溯源表';

CREATE TABLE IF NOT EXISTS skill_tag (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tag_name VARCHAR(100) NOT NULL COMMENT '标签名称',
  tag_type VARCHAR(20) NOT NULL COMMENT 'SKILL/TOOL/ABILITY',
  first_seen_at DATETIME DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_tag_name (tag_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='技能标签表';

CREATE TABLE IF NOT EXISTS job_skill (
  id BIGINT NOT NULL AUTO_INCREMENT,
  job_id BIGINT NOT NULL,
  skill_tag_id BIGINT NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_job_skill (job_id, skill_tag_id),
  KEY idx_skill_tag (skill_tag_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='岗位-技能关联表';

CREATE TABLE IF NOT EXISTS import_task (
  id BIGINT NOT NULL AUTO_INCREMENT,
  task_id VARCHAR(64) NOT NULL COMMENT '业务任务号',
  file_name VARCHAR(255) NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/RUNNING/DONE/FAILED',
  total INT NOT NULL DEFAULT 0,
  success INT NOT NULL DEFAULT 0,
  failed INT NOT NULL DEFAULT 0,
  error_report LONGTEXT,
  created_by VARCHAR(64) DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  finished_at DATETIME DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_task_id (task_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='导入任务表';

CREATE TABLE IF NOT EXISTS data_quality_issue (
  id BIGINT NOT NULL AUTO_INCREMENT,
  job_id BIGINT DEFAULT NULL,
  task_id VARCHAR(64) DEFAULT NULL,
  issue_type VARCHAR(50) NOT NULL COMMENT 'MISSING/DUPLICATE/ABNORMAL',
  detail VARCHAR(500) DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_issue_task (task_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据质量问题表';

CREATE TABLE IF NOT EXISTS collection_task (
  id BIGINT NOT NULL AUTO_INCREMENT,
  task_name VARCHAR(100) NOT NULL,
  source_type VARCHAR(30) NOT NULL DEFAULT 'FILE' COMMENT 'FILE/IMPORT/HTTP/API/CRAWLER',
  source_url VARCHAR(500) DEFAULT NULL,
  cron_expr VARCHAR(50) DEFAULT NULL,
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  last_run_at DATETIME DEFAULT NULL,
  last_status VARCHAR(20) DEFAULT NULL COMMENT 'SUCCESS/FAILED',
  last_message VARCHAR(500) DEFAULT NULL COMMENT '最近一次执行结果说明',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采集任务配置表';

CREATE TABLE IF NOT EXISTS report_task (
  id BIGINT NOT NULL AUTO_INCREMENT,
  task_id VARCHAR(64) NOT NULL COMMENT '业务任务号',
  report_type VARCHAR(30) NOT NULL COMMENT 'ANNUAL_DOCX/ANNUAL_PDF/ANNUAL_EXCEL',
  report_year INT NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/RUNNING/DONE/FAILED',
  file_name VARCHAR(255) DEFAULT NULL,
  file_size BIGINT NOT NULL DEFAULT 0,
  message VARCHAR(500) DEFAULT NULL,
  created_by VARCHAR(64) DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  finished_at DATETIME DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_report_task_id (task_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='报告生成任务表';

INSERT INTO skill_tag (tag_name, tag_type) VALUES
  ('Java','SKILL'),('Python','SKILL'),('Go','SKILL'),('C++','SKILL'),('JavaScript','SKILL'),('TypeScript','SKILL'),
  ('SQL','SKILL'),('Spring Boot','SKILL'),('Spring Cloud','SKILL'),('Vue','SKILL'),('React','SKILL'),
  ('MySQL','TOOL'),('Redis','TOOL'),('Docker','TOOL'),('Kubernetes','TOOL'),('Git','TOOL'),('Maven','TOOL'),
  ('Linux','TOOL'),('Elasticsearch','TOOL'),('RocketMQ','TOOL'),('Kafka','TOOL'),('Nginx','TOOL'),
  ('微服务','ABILITY'),('高并发','ABILITY'),('性能优化','ABILITY'),('数据分析','ABILITY'),('机器学习','ABILITY'),
  ('大模型','ABILITY'),('自动化测试','ABILITY'),('项目管理','ABILITY'),('团队协作','ABILITY'),('沟通能力','ABILITY')
ON DUPLICATE KEY UPDATE tag_type = VALUES(tag_type);

-- ============================================================
-- 3. ai_db
-- ============================================================
USE ai_db;

CREATE TABLE IF NOT EXISTS extraction_result (
  id BIGINT NOT NULL AUTO_INCREMENT,
  job_id BIGINT NOT NULL,
  skills TEXT COMMENT '技能 JSON 数组',
  tools TEXT COMMENT '工具 JSON 数组',
  abilities TEXT COMMENT '工程能力 JSON 数组',
  raw_response LONGTEXT,
  model_name VARCHAR(100) DEFAULT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'SUCCESS',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_extract_job (job_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='抽取结果表';

CREATE TABLE IF NOT EXISTS demand_forecast (
  id BIGINT NOT NULL AUTO_INCREMENT,
  region VARCHAR(50) NOT NULL,
  forecast_month VARCHAR(7) NOT NULL COMMENT 'YYYY-MM',
  demand_value INT NOT NULL,
  model_name VARCHAR(100) NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_forecast (region, forecast_month, model_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预测结果表';

CREATE TABLE IF NOT EXISTS llm_call_log (
  id BIGINT NOT NULL AUTO_INCREMENT,
  request_id VARCHAR(64) NOT NULL,
  model_name VARCHAR(100) NOT NULL,
  prompt_tokens INT DEFAULT NULL,
  completion_tokens INT DEFAULT NULL,
  latency_ms INT DEFAULT NULL,
  status VARCHAR(20) NOT NULL,
  error_message VARCHAR(500) DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_llm_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='大模型调用日志表';

-- ============================================================
-- 4. curriculum_db
-- ============================================================
USE curriculum_db;

CREATE TABLE IF NOT EXISTS course (
  id BIGINT NOT NULL AUTO_INCREMENT,
  course_code VARCHAR(50) NOT NULL,
  course_name VARCHAR(200) NOT NULL,
  credit DECIMAL(3,1) DEFAULT NULL,
  description TEXT,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_course_code (course_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程表';

CREATE TABLE IF NOT EXISTS knowledge_point (
  id BIGINT NOT NULL AUTO_INCREMENT,
  point_name VARCHAR(200) NOT NULL,
  point_type VARCHAR(20) NOT NULL COMMENT 'KNOWLEDGE/SKILL',
  description TEXT,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识技能点表';

CREATE TABLE IF NOT EXISTS course_knowledge_point (
  id BIGINT NOT NULL AUTO_INCREMENT,
  course_id BIGINT NOT NULL,
  point_id BIGINT NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_course_point (course_id, point_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程-知识技能点关联表';

CREATE TABLE IF NOT EXISTS project_case (
  id BIGINT NOT NULL AUTO_INCREMENT,
  case_name VARCHAR(200) NOT NULL,
  course_id BIGINT DEFAULT NULL,
  difficulty VARCHAR(20) DEFAULT NULL COMMENT '基础/进阶/综合',
  resource_url VARCHAR(500) DEFAULT NULL,
  description TEXT,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='项目案例表';

CREATE TABLE IF NOT EXISTS major_adjustment_advice (
  id BIGINT NOT NULL AUTO_INCREMENT,
  title VARCHAR(200) NOT NULL,
  content TEXT NOT NULL,
  submitter_id BIGINT NOT NULL,
  submitter_name VARCHAR(64) DEFAULT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED',
  approver_id BIGINT DEFAULT NULL,
  approver_name VARCHAR(64) DEFAULT NULL,
  comment VARCHAR(500) DEFAULT NULL,
  approved_at DATETIME DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_advice_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='专业调整建议表';

INSERT INTO course (course_code, course_name, credit, description) VALUES
  ('SE101', '软件工程导论', 3.0, '软件工程基本概念、过程模型与职业规范'),
  ('SE201', 'Java企业级开发', 4.0, 'Spring Boot、Spring Cloud 与微服务工程实践'),
  ('SE301', 'AI协同开发实践', 3.0, '大模型辅助需求分析、编码、测试与代码评审'),
  ('SE302', '软件测试与质量保障', 3.0, '自动化测试、性能测试与质量管理'),
  ('SE401', '产业数据分析与可视化', 3.0, '岗位数据治理、统计分析与可视化呈现')
ON DUPLICATE KEY UPDATE course_name = VALUES(course_name);

INSERT INTO knowledge_point (point_name, point_type, description) VALUES
  ('需求分析与建模', 'KNOWLEDGE', '用例建模、领域建模与需求规格编写'),
  ('Spring Boot 工程化', 'SKILL', '分层架构、配置管理与接口开发'),
  ('微服务架构', 'SKILL', '服务拆分、注册发现、网关与容错'),
  ('软件测试方法', 'KNOWLEDGE', '单元测试、集成测试与验收测试'),
  ('大模型提示工程', 'SKILL', '结构化 Prompt 设计与结果校验'),
  ('数据分析基础', 'KNOWLEDGE', '描述统计、趋势分析与可视化'),
  ('DevOps 实践', 'SKILL', '容器化、CI/CD 与可观测性'),
  ('工程伦理与合规', 'KNOWLEDGE', '数据来源合法性、隐私保护与职业规范');

INSERT INTO project_case (case_name, course_id, difficulty, description) VALUES
  ('招聘数据采集与清洗平台', 1, '基础', '实现 Excel 导入、去重与质量评分'),
  ('微服务人才需求分析系统', 2, '综合', '网关、注册中心与多服务协作'),
  ('JD 技能智能抽取助手', 3, '进阶', '大模型抽取技能/工具/工程能力'),
  ('岗位需求趋势预测看板', 5, '综合', '时间序列预测与可视化大屏');
