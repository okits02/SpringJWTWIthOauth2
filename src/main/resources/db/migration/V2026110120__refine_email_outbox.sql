-- =====================================================================
-- V2026110120 - hoan thien bang email_outbox cho outbox pattern
--
-- Bang o V2026102114 moi chi luu duoc "mot email can gui". Thieu cac cot
-- de mot job gui lai co the chay an toan:
--
--   1. next_attempt_at: khong co backoff thi job quet lai se lap tuc chon
--      dung row vua that bai, dot het quota SMTP trong vai giay.
--   2. last_error: retry ma khong ghi ly do that bai thi khong debug duoc.
--   3. sent_at: biet email di luc nao (created_at chi la luc xep hang).
--   4. email_type: phan biet OTP / reset password / verify email - can cho
--      rate limit va cho viec tra loi "da gui email nao cho user nay".
--   5. version: hai instance cua service cung quet mot row -> gui trung.
--      Optimistic lock cua Hibernate (@Version) chan viec do.
--
-- Doi luon DEFAULT cua status: 'PENDING_RETRY' sai nghia cho row vua tao -
-- no chua tung duoc gui thi khong phai dang "retry". Mac dinh la 'PENDING'.
-- =====================================================================

ALTER TABLE email_outbox
    ADD COLUMN email_type      VARCHAR(50)   NULL AFTER user_id,
    ADD COLUMN next_attempt_at DATETIME(6)   NULL AFTER retry_count,
    ADD COLUMN last_error      VARCHAR(1000) NULL AFTER next_attempt_at,
    ADD COLUMN sent_at         DATETIME(6)   NULL AFTER last_error,
    ADD COLUMN version         INT           NOT NULL DEFAULT 0 AFTER sent_at;

-- status: doi default sang PENDING va chuyen cac row cu (neu co) sang
-- PENDING - chung chua tung duoc gui vi job gui chua ton tai.
ALTER TABLE email_outbox
    MODIFY COLUMN status VARCHAR(20) NOT NULL DEFAULT 'PENDING';

UPDATE email_outbox SET status = 'PENDING' WHERE status = 'PENDING_RETRY' AND retry_count = 0;

-- Row dang cho gui phai co moc thoi diem duoc phep thu lai. NOT NULL vi mot
-- row co next_attempt_at = NULL khong bao gio thoa "next_attempt_at <= now()",
-- tuc la email nam lai trong bang mai mai ma khong ai bao loi. Entity set gia
-- tri nay o @PrePersist - DEFAULT duoi day chi la luoi do cho duong ghi khac,
-- vi Hibernate luon dua cot vao cau INSERT nen DEFAULT khong duoc ap dung.
UPDATE email_outbox SET next_attempt_at = created_at WHERE next_attempt_at IS NULL;

-- created_at / updated_at dang NULL-able: mot row khong co created_at se
-- khong bao gio bi job chon (dieu kien ORDER BY/WHERE bo qua NULL), tuc la
-- email bi mat im lang. Siet lai NOT NULL.
UPDATE email_outbox SET created_at = CURRENT_TIMESTAMP(6) WHERE created_at IS NULL;
UPDATE email_outbox SET updated_at = CURRENT_TIMESTAMP(6) WHERE updated_at IS NULL;

ALTER TABLE email_outbox
    MODIFY COLUMN next_attempt_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    MODIFY COLUMN created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    MODIFY COLUMN updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6);

-- Index claim: job quet theo "row nao den gio duoc gui lai", khong phai
-- theo thu tu tao. Index cu (status, created_at) khong phuc vu dieu kien do.
ALTER TABLE email_outbox
    DROP INDEX idx_outbox_claim,
    ADD KEY idx_outbox_claim (status, next_attempt_at);

-- Phuc vu job don bang: xoa cac email da gui xong qua lau.
ALTER TABLE email_outbox
    ADD KEY idx_outbox_sent_at (sent_at);
