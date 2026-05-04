package com.bancofortaleza.authentication.repository.authentication.jpa;

import com.bancofortaleza.authentication.repository.authentication.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuthenticationJpaRepository extends JpaRepository<UserEntity, Integer> {
}
