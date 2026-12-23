-- SmartBachat Plus — MySQL Schema for HostKarle (https://savezpschools.in/bachatgat/)
-- Import this file once inside cPanel -> phpMyAdmin into your chosen MySQL database.
-- All tables use the `bg_` prefix so they never collide with any existing website tables.

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE IF NOT EXISTS `bg_groups` (
    `id` VARCHAR(40) NOT NULL,
    `name` VARCHAR(120) NOT NULL,
    `monthly_saving_amount` DOUBLE NOT NULL DEFAULT 1000,
    `interest_rate_percent` DOUBLE NOT NULL DEFAULT 1,
    `secondary_interest_rate_percent` DOUBLE NOT NULL DEFAULT 2,
    `late_fee_amount` DOUBLE NOT NULL DEFAULT 50,
    `due_day_of_month` INT NOT NULL DEFAULT 3,
    `daily_fine_amount` DOUBLE NOT NULL DEFAULT 5,
    `bank_name` VARCHAR(120) NOT NULL DEFAULT '',
    `establishment_date_millis` BIGINT NULL DEFAULT NULL,
    `president_name` VARCHAR(100) NOT NULL DEFAULT '',
    `president_phone` VARCHAR(25) NOT NULL DEFAULT '',
    `secretary_name` VARCHAR(100) NOT NULL DEFAULT '',
    `secretary_phone` VARCHAR(25) NOT NULL DEFAULT '',
    `start_month` INT NOT NULL DEFAULT 1,
    `start_year` INT NOT NULL DEFAULT 2026,
    `president_password_hash` VARCHAR(255) NULL DEFAULT NULL,
    `secretary_password_hash` VARCHAR(255) NULL DEFAULT NULL,
    `elevated_password_hash` VARCHAR(255) NULL DEFAULT NULL,
    `sync_version` BIGINT NOT NULL DEFAULT 1,
    `created_at_millis` BIGINT NOT NULL,
    `updated_at_millis` BIGINT NOT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `bg_members` (
    `id` VARCHAR(128) NOT NULL,
    `group_id` VARCHAR(40) NOT NULL,
    `name` VARCHAR(100) NOT NULL,
    `phone` VARCHAR(25) NOT NULL DEFAULT '',
    `email` VARCHAR(160) NOT NULL DEFAULT '',
    `role` ENUM('PRESIDENT', 'SECRETARY', 'TREASURER', 'MEMBER') NOT NULL DEFAULT 'MEMBER',
    `joined_at_millis` BIGINT NOT NULL,
    `password_hash` VARCHAR(255) NOT NULL DEFAULT '',
    `updated_at_millis` BIGINT NOT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_bg_members_group` (`group_id`),
    CONSTRAINT `fk_bg_members_group`
        FOREIGN KEY (`group_id`) REFERENCES `bg_groups` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `bg_transactions` (
    `id` VARCHAR(128) NOT NULL,
    `group_id` VARCHAR(40) NOT NULL,
    `member_id` VARCHAR(128) NULL DEFAULT NULL,
    `type` VARCHAR(50) NOT NULL,
    `amount` DOUBLE NOT NULL,
    `date_millis` BIGINT NOT NULL,
    `note` VARCHAR(200) NOT NULL DEFAULT '',
    `loan_id` VARCHAR(128) NULL DEFAULT NULL,
    `interest_rate_percent` DOUBLE NULL DEFAULT NULL,
    `billing_year_month` VARCHAR(12) NULL DEFAULT NULL,
    `created_at_millis` BIGINT NOT NULL,
    `updated_at_millis` BIGINT NOT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_bg_tx_group` (`group_id`),
    KEY `idx_bg_tx_member` (`member_id`),
    KEY `idx_bg_tx_date` (`date_millis`),
    CONSTRAINT `fk_bg_tx_group`
        FOREIGN KEY (`group_id`) REFERENCES `bg_groups` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `bg_loan_accounts` (
    `id` VARCHAR(128) NOT NULL,
    `group_id` VARCHAR(40) NOT NULL,
    `member_id` VARCHAR(128) NOT NULL,
    `principal_amount` DOUBLE NOT NULL,
    `remaining_principal` DOUBLE NOT NULL,
    `interest_rate_percent` DOUBLE NOT NULL DEFAULT 1,
    `disbursed_at_millis` BIGINT NOT NULL,
    `status` ENUM('ACTIVE', 'CLOSED') NOT NULL DEFAULT 'ACTIVE',
    `note` VARCHAR(200) NOT NULL DEFAULT '',
    `updated_at_millis` BIGINT NOT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_bg_loans_group` (`group_id`),
    KEY `idx_bg_loans_member` (`member_id`),
    CONSTRAINT `fk_bg_loans_group`
        FOREIGN KEY (`group_id`) REFERENCES `bg_groups` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `bg_loan_requests` (
    `id` VARCHAR(128) NOT NULL,
    `group_id` VARCHAR(40) NOT NULL,
    `member_id` VARCHAR(128) NOT NULL,
    `requested_amount` DOUBLE NOT NULL,
    `interest_rate_percent` DOUBLE NOT NULL DEFAULT 1,
    `requested_at_millis` BIGINT NOT NULL,
    `status` ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    `note` VARCHAR(200) NOT NULL DEFAULT '',
    `updated_at_millis` BIGINT NOT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_bg_req_group` (`group_id`),
    KEY `idx_bg_req_member` (`member_id`),
    CONSTRAINT `fk_bg_req_group`
        FOREIGN KEY (`group_id`) REFERENCES `bg_groups` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `bg_notices` (
    `id` VARCHAR(128) NOT NULL,
    `group_id` VARCHAR(40) NOT NULL,
    `title` VARCHAR(160) NOT NULL,
    `content` TEXT NOT NULL,
    `created_at_millis` BIGINT NOT NULL,
    `created_by_role` VARCHAR(40) NOT NULL DEFAULT '',
    `updated_at_millis` BIGINT NOT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_bg_notices_group` (`group_id`),
    CONSTRAINT `fk_bg_notices_group`
        FOREIGN KEY (`group_id`) REFERENCES `bg_groups` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `bg_external_borrowings` (
    `id` VARCHAR(128) NOT NULL,
    `group_id` VARCHAR(40) NOT NULL,
    `source_type` VARCHAR(30) NOT NULL DEFAULT 'BANK',
    `lender_name` VARCHAR(120) NOT NULL,
    `principal_amount` DOUBLE NOT NULL,
    `remaining_principal` DOUBLE NOT NULL,
    `interest_rate_percent` DOUBLE NOT NULL DEFAULT 1,
    `interest_rate_basis` VARCHAR(20) NOT NULL DEFAULT 'MONTHLY',
    `interest_interval` VARCHAR(20) NOT NULL DEFAULT 'MONTHLY',
    `custom_interval_days` INT NOT NULL DEFAULT 30,
    `start_date_millis` BIGINT NOT NULL,
    `status` ENUM('ACTIVE', 'CLOSED') NOT NULL DEFAULT 'ACTIVE',
    `note` VARCHAR(200) NOT NULL DEFAULT '',
    `updated_at_millis` BIGINT NOT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_bg_extb_group` (`group_id`),
    CONSTRAINT `fk_bg_extb_group`
        FOREIGN KEY (`group_id`) REFERENCES `bg_groups` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `bg_external_investments` (
    `id` VARCHAR(128) NOT NULL,
    `group_id` VARCHAR(40) NOT NULL,
    `investment_type` VARCHAR(30) NOT NULL DEFAULT 'BANK_FD',
    `institution_name` VARCHAR(120) NOT NULL,
    `principal_amount` DOUBLE NOT NULL,
    `remaining_principal` DOUBLE NOT NULL,
    `interest_rate_percent` DOUBLE NOT NULL DEFAULT 7,
    `interest_rate_basis` VARCHAR(20) NOT NULL DEFAULT 'ANNUAL',
    `start_date_millis` BIGINT NOT NULL,
    `maturity_date_millis` BIGINT NOT NULL DEFAULT 0,
    `status` ENUM('ACTIVE', 'CLOSED') NOT NULL DEFAULT 'ACTIVE',
    `note` VARCHAR(200) NOT NULL DEFAULT '',
    `updated_at_millis` BIGINT NOT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_bg_exti_group` (`group_id`),
    CONSTRAINT `fk_bg_exti_group`
        FOREIGN KEY (`group_id`) REFERENCES `bg_groups` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `bg_admin_config` (
    `id` INT NOT NULL,
    `pin_hash` VARCHAR(255) NOT NULL,
    `updated_at_millis` BIGINT NOT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `bg_sessions` (
    `token_hash` CHAR(64) NOT NULL,
    `role` ENUM('MEMBER', 'OFFICER', 'SUPER_ADMIN') NOT NULL,
    `group_id` VARCHAR(40) NULL DEFAULT NULL,
    `member_id` VARCHAR(128) NULL DEFAULT NULL,
    `officer_role` VARCHAR(20) NULL DEFAULT NULL,
    `expires_at_millis` BIGINT NOT NULL,
    `created_at_millis` BIGINT NOT NULL,
    PRIMARY KEY (`token_hash`),
    KEY `idx_bg_sessions_expires` (`expires_at_millis`),
    KEY `idx_bg_sessions_group` (`group_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `bg_rate_limits` (
    `ip_hash` CHAR(64) NOT NULL,
    `window_start_millis` BIGINT NOT NULL,
    `attempts` INT NOT NULL DEFAULT 1,
    PRIMARY KEY (`ip_hash`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `bg_app_config` (
    `id` INT NOT NULL,
    `announcement_enabled` TINYINT(1) NOT NULL DEFAULT 0,
    `announcement_title` VARCHAR(160) NOT NULL DEFAULT '',
    `announcement_message` VARCHAR(600) NOT NULL DEFAULT '',
    `latest_version_code` INT NOT NULL DEFAULT 24,
    `min_supported_version_code` INT NOT NULL DEFAULT 1,
    `update_message` VARCHAR(240) NOT NULL DEFAULT '',
    `default_monthly_saving` DOUBLE NOT NULL DEFAULT 1000,
    `default_regular_rate` DOUBLE NOT NULL DEFAULT 1,
    `default_extra_rate` DOUBLE NOT NULL DEFAULT 2,
    `default_late_fee` DOUBLE NOT NULL DEFAULT 50,
    `default_due_day` INT NOT NULL DEFAULT 3,
    `default_daily_fine` DOUBLE NOT NULL DEFAULT 5,
    `support_email` VARCHAR(160) NOT NULL DEFAULT 'padmakarshinde043@gmail.com',
    `updated_at_millis` BIGINT NOT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET FOREIGN_KEY_CHECKS = 1;
