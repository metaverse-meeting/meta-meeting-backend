package com.sseomple.domain.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sseomple.domain.user.entity.UniversityEmailDomain;

public interface UniversityEmailDomainRepository extends JpaRepository<UniversityEmailDomain, String> {
}
