-- C01: account, identity and bank card schema.
-- MySQL 8.0.19+, InnoDB, UTF-8, UTC timestamps.

CREATE TABLE user_account (
    account_id       CHAR(36) NOT NULL,
    username         VARCHAR(64) NOT NULL,
    password         VARCHAR(255) NOT NULL,
    phone            VARCHAR(32) NOT NULL,
    role             VARCHAR(20) NOT NULL DEFAULT 'BORROWER',
    real_name_status VARCHAR(20) NOT NULL DEFAULT 'UNVERIFIED',
    created_at       DATETIME(6) NOT NULL COMMENT 'UTC',
    PRIMARY KEY (account_id),
    CONSTRAINT uk_user_account_username UNIQUE (username),
    CONSTRAINT uk_user_account_phone UNIQUE (phone),
    CONSTRAINT chk_user_account_role
        CHECK (role IN ('BORROWER', 'REVIEWER')),
    CONSTRAINT chk_user_account_real_name_status
        CHECK (real_name_status IN ('UNVERIFIED', 'VERIFIED'))
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE identity_profile (
    account_id       CHAR(36) NOT NULL,
    real_name        VARCHAR(100) NOT NULL,
    id_number        VARCHAR(32) NOT NULL,
    real_name_status VARCHAR(20) NOT NULL,
    verified_at      DATETIME(6) NOT NULL COMMENT 'UTC',
    PRIMARY KEY (account_id),
    CONSTRAINT uk_identity_profile_id_number UNIQUE (id_number),
    CONSTRAINT fk_identity_profile_account
        FOREIGN KEY (account_id)
        REFERENCES user_account(account_id)
        ON UPDATE RESTRICT
        ON DELETE RESTRICT,
    CONSTRAINT chk_identity_profile_status
        CHECK (real_name_status IN ('UNVERIFIED', 'VERIFIED'))
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE bank_card (
    card_id     CHAR(36) NOT NULL,
    account_id  CHAR(36) NOT NULL,
    card_number VARCHAR(32) NOT NULL,
    bank_name   VARCHAR(100) NOT NULL,
    bound_at    DATETIME(6) NOT NULL COMMENT 'UTC',
    PRIMARY KEY (card_id),
    CONSTRAINT uk_bank_card_card_number UNIQUE (card_number),
    CONSTRAINT fk_bank_card_account
        FOREIGN KEY (account_id)
        REFERENCES user_account(account_id)
        ON UPDATE RESTRICT
        ON DELETE RESTRICT,
    INDEX idx_bank_card_account_bound (account_id, bound_at, card_id)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
