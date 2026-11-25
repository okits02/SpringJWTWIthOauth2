package com.okits02.SpringJWTWithOauth2.repository.redis;

import org.springframework.data.repository.CrudRepository;

import com.okits02.SpringJWTWithOauth2.model.entity.OneTimePassword;

public interface OneTimePasswordRepository extends CrudRepository<OneTimePassword, String> {
    java.util.Optional<OneTimePassword> findByUserId(String userId);
}
