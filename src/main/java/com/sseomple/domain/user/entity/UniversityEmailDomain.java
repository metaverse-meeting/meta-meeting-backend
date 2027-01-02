package com.sseomple.domain.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "university_email_domains")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UniversityEmailDomain {

    @Id
    @Getter
    @Column(length = 253)
    private String domain;

    @Getter
    @Column(name = "university_name", nullable = false, length = 100)
    private String universityName;
}
