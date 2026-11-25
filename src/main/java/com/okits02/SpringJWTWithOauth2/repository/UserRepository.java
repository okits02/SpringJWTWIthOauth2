package com.okits02.SpringJWTWithOauth2.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.okits02.SpringJWTWithOauth2.model.entity.Users;
import com.okits02.SpringJWTWithOauth2.projection.UserSummaryProjection;

public interface UserRepository extends JpaRepository<Users, String> {

    boolean existsByUserName(String username);

    boolean existsByEmail(String email);

    Optional<Users> findByUserName(String username);

    @Query(
            value =
                    """
		SELECT
			id as id,
			user_name as userName,
			email as email,
			first_name as firstName,
			last_name as lastName,
			phone as phone,
			dob as dob,
			COALESCE(GROUP_CONCAT(r.role.name), '') AS roles
		FROM users u
		LEFT JOIN user_roles ur ON ur.user_id = u.id
		LEFT JOIN role r ON r.name = ur.role_name
		WHERE u.id_deleted = false
		GROUP BY u.id
			u.user_name,
			u.email,
			u.first_name,
			u.last_name,
			u.phone,
			u.dob,
		ORDER BY u.created_at DESC
	""",
            countQuery = """
		SELECT COUNT(*)
		FROM users u
		WHERE u.is_deleted = false
	""",
            nativeQuery = true)
    Page<UserSummaryProjection> getAllUserSummaryProjection(Pageable pageable);

    @Query(
            value =
                    """
		SELECT
			u.id AS id,
			u.user_name AS userName,
			u.email AS email,
			u.first_name AS firstName,
			u.last_name AS lastName,
			u.phone AS phone,
			u.dob AS dob,
			COALESCE(GROUP_CONCAT(DISTINCT r.name), '') AS roles
		FROM users u
		LEFT JOIN user_roles ur ON ur.user_id = u.id
		LEFT JOIN role r ON r.name = ur.role_name
		WHERE MATCH(u.user_name, u.first_name, u.last_name, u.email)
			AGAINST(:keyword IN BOOLEAN MODE)
		GROUP BY
			u.id,
			u.user_name,
			u.email,
			u.first_name,
			u.last_name,
			u.phone,
			u.dob,
			u.created_at
		ORDER BY u.created_at DESC
	""",
            countQuery =
                    """
		SELECT COUNT(DISTINCT u.id)
		FROM users u
		WHERE MATCH(u.user_name, u.first_name, u.last_name, u.email)
			AGAINST(:keyword IN BOOLEAN MODE)
	""",
            nativeQuery = true)
    Page<UserSummaryProjection> searchFullTextUsers(@Param("keyword") String keyword, Pageable pageable);
}
