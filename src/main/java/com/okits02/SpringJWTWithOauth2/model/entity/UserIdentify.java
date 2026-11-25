package com.okits02.SpringJWTWithOauth2.model.entity;

import java.io.Serializable;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import com.okits02.SpringJWTWithOauth2.enums.AuthProvide;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(
        name = "user_identities",
        uniqueConstraints = {
            @UniqueConstraint(
                    name = "uk_user_identities_provider_uid",
                    columnNames = {"provider", "provider_uid"}),
            @UniqueConstraint(
                    name = "uk_user_identities_user_provider",
                    columnNames = {"user_id", "provider"})
        })
@Builder
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
@ToString
public class UserIdentify implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    String id;

    @Column(name = "user_id", nullable = false, updatable = false)
    String userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "provider", length = 20, nullable = false, updatable = false)
    AuthProvide provider;

    @Column(name = "provider_uid", nullable = false, updatable = false)
    String providerUid;

    @Column(name = "email")
    String email;

    @Column(name = "email_verified", nullable = false)
    @Builder.Default
    Boolean emailVerified = false;

    @CreationTimestamp
    @Column(name = "linked_at", updatable = false)
    LocalDateTime linkedAt;

    @Column(name = "last_login_at")
    LocalDateTime lastLoginAt;
}
