package com.okits02.SpringJWTWithOauth2.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.okits02.SpringJWTWithOauth2.model.entity.EmailOutbox;

public interface EmailOutboxRepository extends JpaRepository<EmailOutbox, String> {}
