package com.sseomple.domain.user.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sseomple.domain.user.entity.UniversityEmailDomain;

public interface UniversityEmailDomainRepository extends JpaRepository<UniversityEmailDomain, String> {

    List<UniversityEmailDomain> findTop30ByUniversityNameContainingOrderByUniversityNameAscDomainAsc(String query);
}
