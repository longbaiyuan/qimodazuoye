-- ============================================================
-- 税务业务基础管理系统 / MySQL 8 初始化脚本
-- JavaEE8 + javax.* + Tomcat 9 基线；与 Database.createSchema() 完全一致
-- 导入：mysql -h 127.0.0.1 -P 3307 -u root --default-character-set=utf8mb4 < sql/init.sql
-- 说明：演示数据由应用首次启动时 SeedData.seed() 自动写入，无需手工 INSERT
-- ============================================================
CREATE DATABASE IF NOT EXISTS taxdb
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;
USE taxdb;

CREATE TABLE IF NOT EXISTS sys_user (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(64) NOT NULL UNIQUE,
  password VARCHAR(128) NOT NULL,
  display_name VARCHAR(64) NOT NULL,
  user_role VARCHAR(20) NOT NULL,
  taxpayer_id BIGINT,
  status VARCHAR(20) NOT NULL,
  created_at VARCHAR(32) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统账号';

CREATE TABLE IF NOT EXISTS taxpayer (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  taxpayer_no VARCHAR(32) NOT NULL UNIQUE,
  name VARCHAR(128) NOT NULL,
  taxpayer_type VARCHAR(32) NOT NULL,
  legal_person VARCHAR(64),
  id_card VARCHAR(32),
  phone VARCHAR(32),
  email VARCHAR(128),
  address VARCHAR(255),
  industry VARCHAR(64),
  registration_date VARCHAR(16),
  tax_office VARCHAR(64),
  status VARCHAR(20) NOT NULL,
  created_at VARCHAR(32) NOT NULL,
  updated_at VARCHAR(32),
  INDEX idx_taxpayer_no (taxpayer_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='纳税人档案';

CREATE TABLE IF NOT EXISTS tax_type (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(32) NOT NULL UNIQUE,
  name VARCHAR(64) NOT NULL,
  rate DECIMAL(10,4) NOT NULL,
  description VARCHAR(255),
  status VARCHAR(20) NOT NULL,
  created_at VARCHAR(32) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='税种与税率';

CREATE TABLE IF NOT EXISTS tax_declaration (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  declaration_no VARCHAR(40) NOT NULL UNIQUE,
  taxpayer_id BIGINT NOT NULL,
  tax_type_id BIGINT NOT NULL,
  period_start VARCHAR(16) NOT NULL,
  period_end VARCHAR(16) NOT NULL,
  taxable_amount DECIMAL(18,2) NOT NULL,
  tax_rate DECIMAL(10,4) NOT NULL,
  tax_amount DECIMAL(18,2) NOT NULL,
  paid_amount DECIMAL(18,2) NOT NULL DEFAULT 0,
  status VARCHAR(20) NOT NULL,
  submit_time VARCHAR(32),
  reviewer VARCHAR(64),
  review_time VARCHAR(32),
  review_comment VARCHAR(500),
  created_at VARCHAR(32) NOT NULL,
  updated_at VARCHAR(32),
  INDEX idx_declaration_taxpayer (taxpayer_id),
  INDEX idx_declaration_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='纳税申报单';

CREATE TABLE IF NOT EXISTS audit_record (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  declaration_id BIGINT NOT NULL,
  declaration_no VARCHAR(40) NOT NULL,
  action VARCHAR(32) NOT NULL,
  comment VARCHAR(500),
  auditor VARCHAR(64),
  created_at VARCHAR(32) NOT NULL,
  INDEX idx_audit_declaration (declaration_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='审核留痕';

CREATE TABLE IF NOT EXISTS payment (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  payment_no VARCHAR(40) NOT NULL UNIQUE,
  declaration_id BIGINT NOT NULL,
  amount DECIMAL(18,2) NOT NULL,
  method VARCHAR(32) NOT NULL,
  payment_date VARCHAR(32) NOT NULL,
  status VARCHAR(20) NOT NULL,
  operator VARCHAR(64),
  created_at VARCHAR(32) NOT NULL,
  INDEX idx_payment_declaration (declaration_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='缴款记录';

CREATE TABLE IF NOT EXISTS invoice (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  invoice_no VARCHAR(40) NOT NULL UNIQUE,
  taxpayer_id BIGINT NOT NULL,
  invoice_type VARCHAR(32) NOT NULL,
  amount DECIMAL(18,2) NOT NULL,
  tax_amount DECIMAL(18,2) NOT NULL,
  issue_date VARCHAR(16) NOT NULL,
  status VARCHAR(20) NOT NULL,
  remark VARCHAR(255),
  created_at VARCHAR(32) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='发票';

CREATE TABLE IF NOT EXISTS operation_log (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(64),
  module VARCHAR(32) NOT NULL,
  action VARCHAR(32) NOT NULL,
  detail VARCHAR(500),
  created_at VARCHAR(32) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志';

-- 验证
SELECT 'taxdb 初始化完成' AS result, COUNT(*) AS table_count
FROM information_schema.tables WHERE table_schema = 'taxdb';
