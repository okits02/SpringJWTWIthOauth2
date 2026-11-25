package com.okits02.SpringJWTWithOauth2.model.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.okits02.SpringJWTWithOauth2.enums.EmailStatus;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.FieldDefaults;

/**
 * Mot email dang cho gui (outbox pattern): nghiep vu chi ghi row vao bang nay
 * trong cung transaction voi viec no dang lam, roi mot job rieng moi goi SMTP.
 * Nho vay SMTP cham hay chet khong lam rollback nghiep vu.
 *
 * <p><b>Khong khai bao quan he JPA.</b> {@link #userId} la cot thuong, khong
 * phai {@code @ManyToOne Users}. Quan he van ton tai tren DB (FK
 * {@code fk_outbox_user}) nhung Hibernate khong quan ly no:
 *
 * <ul>
 *   <li>Mot {@code @ManyToOne} LAZY van sinh mot query cho moi row khi co ai
 *       cham vao {@code getUser()} - job quet 500 email se ban 501 query.
 *   <li>Chieu nguoc lai ({@code Users.emailOutboxes}) con nang hon: moi lan
 *       load user la mot collection co the lon khong gioi han bi keo theo.
 * </ul>
 *
 * <p>Can thong tin user thi join tay trong repository (JPQL entity join hoac
 * native query) va tra ve projection - lay dung cot can dung.
 */
@Entity
@Table(
        name = "email_outbox",
        indexes = {
            @Index(name = "idx_outbox_claim", columnList = "status, next_attempt_at"),
            @Index(name = "idx_outbox_user", columnList = "user_id"),
            @Index(name = "idx_outbox_recipient", columnList = "recipient_email"),
            @Index(name = "idx_outbox_sent_at", columnList = "sent_at")
        })
@Builder
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
@ToString(exclude = {"body", "lastError"})
@FieldDefaults(level = AccessLevel.PRIVATE)
public class EmailOutbox {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    String id;

    @Column(name = "user_id")
    String userId;

    @Column(name = "email_type", length = 50)
    String emailType;

    @Column(name = "recipient_email", nullable = false)
    String recipientEmail;

    @Column(name = "recipient_name")
    String recipientName;

    @Column(name = "subject", length = 500)
    String subject;

    @Column(name = "body", columnDefinition = "TEXT")
    String body;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    @Builder.Default
    EmailStatus status = EmailStatus.PENDING;

    @Column(name = "retry_count", nullable = false)
    @Builder.Default
    Integer retryCount = 0;

    /**
     * Thoi diem som nhat duoc phep thu gui lai. Job chi chon row co
     * {@code next_attempt_at <= now()} - day la cho cai dat exponential
     * backoff, khong co no thi row loi se bi thu lai lien tuc.
     */
    @Column(name = "next_attempt_at", nullable = false)
    LocalDateTime nextAttemptAt;

    /** Loi cua lan thu gan nhat. Cat bot con 1000 ky tu truoc khi ghi. */
    @Column(name = "last_error", length = 1000)
    String lastError;

    /** Luc SMTP nhan email. Khac {@link #createdAt} la luc xep hang. */
    @Column(name = "sent_at")
    LocalDateTime sentAt;

    /**
     * Optimistic lock. Hai instance cung quet bang nay se cung chon mot row;
     * instance thua se nhan {@code OptimisticLockingFailureException} khi ghi
     * thay vi gui email trung.
     */
    @Version
    @Column(name = "version", nullable = false)
    Integer version;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    LocalDateTime updatedAt;

    /**
     * Row moi phai den luot ngay. Dat o @PrePersist chu khong phai
     * {@code @Builder.Default} de moi duong tao object deu duoc bao ve, ke ca
     * {@code new EmailOutbox()} + setter.
     */
    @PrePersist
    void defaultNextAttemptAt() {
        if (nextAttemptAt == null) {
            nextAttemptAt = LocalDateTime.now();
        }
    }
}
