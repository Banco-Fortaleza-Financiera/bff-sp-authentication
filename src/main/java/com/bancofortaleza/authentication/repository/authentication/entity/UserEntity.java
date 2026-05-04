package com.bancofortaleza.authentication.repository.authentication.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "[user]")
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @Column(name = "password", nullable = false, length = 128)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private Status status = Status.ACTIVE;

    @Enumerated(EnumType.STRING)
    @Column(name = "userType", nullable = false, length = 20)
    private UserType userType = UserType.NORMAL;

    public enum Status {
        ACTIVE,
        INACTIVE
    }

    public enum UserType {
        NORMAL,
        ADMIN
    }

}
