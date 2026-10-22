package com.okits02.SpringJWTWithOauth2.repository;

import org.springframework.data.repository.CrudRepository;

import com.okits02.SpringJWTWithOauth2.entity.OneTimePassword;

public interface OneTimePasswordRepository extends CrudRepository<OneTimePassword, String> {
    java.util.Optional<OneTimePassword> findByUserId(String userId);
}
