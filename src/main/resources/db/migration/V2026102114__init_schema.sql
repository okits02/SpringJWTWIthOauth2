-- =====================================================================
-- Schema khoi tao cho identity-service.
--
-- Chup lai toan bo schema dang chay (truoc day do ddl-auto: update sinh ra),
-- da dat lai ten cac foreign key cho de doc thay vi ten bam cua Hibernate,
-- cong them bang user_identities cho dang nhap da nha cung cap.
--
-- Thu tu tao bang tuan theo phu thuoc khoa ngoai:
--   permission, role, users
--     ->  role_permissions, user_roles, user_identities, email_outbox
-- =====================================================================

-- ---------------------------------------------------------------------
-- permission: dinh danh mot quyen don le, khoa chinh la chinh ten quyen
-- ---------------------------------------------------------------------
CREATE TABLE permission (
    name        VARCHAR(255) NOT NULL,
    description VARCHAR(255) NULL,
    PRIMARY KEY (name)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- role: nhom quyen, khoa chinh la ten role (ROLE_ duoc them o tang JWT)
-- ---------------------------------------------------------------------
CREATE TABLE role (
    name        VARCHAR(255) NOT NULL,
    description VARCHAR(255) NULL,
    PRIMARY KEY (name)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- users
--   - user_name / email / phone deu UNIQUE
--   - ft_users_search phuc vu native query searchFullTextUsers()
--   - idx_users_deleted_created phuc vu listing bo qua ban ghi da xoa mem
-- ---------------------------------------------------------------------
CREATE TABLE users (
    id             VARCHAR(255) NOT NULL,
    user_name      VARCHAR(100) NOT NULL,
    password       VARCHAR(255) NULL,
    email          VARCHAR(255) NULL,
    email_verified BOOLEAN      NOT NULL DEFAULT 0,
    phone          VARCHAR(20)  NULL,
    first_name     VARCHAR(255) NULL,
    last_name      VARCHAR(255) NULL,
    dob            DATE         NULL,
    auth_provide   VARCHAR(20)  NOT NULL DEFAULT 'LOCAL',
    is_deleted     BOOLEAN      NOT NULL DEFAULT 0,
    created_at     DATETIME(6)  NULL,
    updated_at     DATETIME(6)  NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_user_name (user_name),
    UNIQUE KEY uk_users_email (email),
    UNIQUE KEY uk_users_phone (phone),
    KEY idx_users_created_at (created_at),
    KEY idx_users_updated_at (updated_at),
    KEY idx_users_deleted_created (is_deleted, created_at DESC),
    FULLTEXT KEY ft_users_search (user_name, first_name, last_name, email)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- role_permissions: bang noi role <-> permission (many-to-many)
-- ---------------------------------------------------------------------
CREATE TABLE role_permissions (
    role_name       VARCHAR(255) NOT NULL,
    permission_name VARCHAR(255) NOT NULL,
    PRIMARY KEY (role_name, permission_name),
    KEY idx_role_permissions_permission (permission_name),
    CONSTRAINT fk_role_permissions_role
        FOREIGN KEY (role_name) REFERENCES role (name),
    CONSTRAINT fk_role_permissions_permission
        FOREIGN KEY (permission_name) REFERENCES permission (name)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- user_roles: bang noi users <-> role (many-to-many)
-- ---------------------------------------------------------------------
CREATE TABLE user_roles (
    user_id   VARCHAR(255) NOT NULL,
    role_name VARCHAR(255) NOT NULL,
    PRIMARY KEY (user_id, role_name),
    KEY idx_user_roles_role (role_name),
    CONSTRAINT fk_user_roles_user
        FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_user_roles_role
        FOREIGN KEY (role_name) REFERENCES role (name)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- user_identities: lien ket mot user voi nhieu nha cung cap dang nhap
--                  (Google, Apple, Facebook, ...).
--
-- Vi sao can bang rieng thay vi cot co o users:
--   - Apple chi tra email o lan authorize DAU TIEN, va ho tro "Hide My
--     Email" (email relay ngau nhien) -> email khong the lam khoa dinh danh.
--   - Facebook co the khong tra email (app-scoped id, can App Review).
--   => Thu duy nhat on dinh la provider_uid (claim "sub" cua provider).
--
-- users.auth_provide van giu nguyen y nghia: cach tao ra account ban dau.
-- Bang nay tra loi cau hoi khac: account nay hien dang link voi nhung
-- provider nao.
-- ---------------------------------------------------------------------
CREATE TABLE user_identities (
    id             VARCHAR(36)  NOT NULL,
    user_id        VARCHAR(255) NOT NULL,
    provider       VARCHAR(20)  NOT NULL,
    provider_uid   VARCHAR(255) NOT NULL COLLATE utf8mb4_bin,
    email          VARCHAR(255) NULL,
    email_verified BOOLEAN      NOT NULL DEFAULT 0,
    linked_at      DATETIME(6)  NULL,
    last_login_at  DATETIME(6)  NULL,
    PRIMARY KEY (id),

    -- Mot danh tinh ben phia provider chi duoc thuoc ve dung mot user.
    -- Day la rao chan chong account takeover: lan dang nhap thu hai cua
    -- cung mot Google account bat buoc phai roi vao dung user cu.
    UNIQUE KEY uk_user_identities_provider_uid (provider, provider_uid),

    -- Mot user chi link toi da mot account tren moi provider.
    UNIQUE KEY uk_user_identities_user_provider (user_id, provider),

    CONSTRAINT fk_user_identities_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- invalidated_token: denylist jti cua access token da bi thu hoi.
-- Ban ghi chi co ich cho den expires_at; can job don dep dinh ky.
-- ---------------------------------------------------------------------
CREATE TABLE invalidated_token (
    id         VARCHAR(36) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_invalidated_expires_at (expires_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- email_outbox: outbox pattern cho email gui di.
--   - idx_outbox_claim phuc vu job quet (status, created_at)
--   - FK ON DELETE SET NULL: xoa user khong lam mat lich su email
-- ---------------------------------------------------------------------
CREATE TABLE email_outbox (
    id              VARCHAR(36)  NOT NULL,
    user_id         VARCHAR(255) NULL,
    recipient_email VARCHAR(255) NOT NULL,
    recipient_name  VARCHAR(255) NULL,
    subject         VARCHAR(500) NULL,
    body            TEXT         NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'PENDING_RETRY',
    retry_count     INT          NOT NULL DEFAULT 0,
    created_at      DATETIME(6)  NULL,
    updated_at      DATETIME(6)  NULL,
    PRIMARY KEY (id),
    KEY idx_outbox_claim (status, created_at),
    KEY idx_outbox_user (user_id),
    KEY idx_outbox_recipient (recipient_email),
    CONSTRAINT fk_outbox_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;
