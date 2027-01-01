package com.sseomple.global.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import com.sseomple.SseompleApplication;
import com.sseomple.TestcontainersConfiguration;

import fixture.AuditedEntity;
import jakarta.persistence.EntityManager;

@DataJpaTest(properties = {"spring.jpa.hibernate.ddl-auto=create-drop", "spring.flyway.enabled=false"})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, JpaAuditingConfig.class, BaseTimeEntityTest.Config.class})
class BaseTimeEntityTest {

    @Autowired
    EntityManager entityManager;

    @Test
    void 저장하면_생성과_수정_시각이_한국_시간으로_기록된다() {
        AuditedEntity entity = new AuditedEntity();
        entityManager.persist(entity);
        entityManager.flush();
        entityManager.refresh(entity);

        LocalDateTime now = LocalDateTime.now(ZoneId.of("Asia/Seoul"));
        assertThat(entity.getCreatedAt()).isCloseTo(now, org.assertj.core.api.Assertions.within(1, ChronoUnit.MINUTES));
        assertThat(entity.getUpdatedAt()).isCloseTo(now, org.assertj.core.api.Assertions.within(1, ChronoUnit.MINUTES));
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EntityScan(basePackageClasses = {SseompleApplication.class, AuditedEntity.class})
    static class Config {
    }
}
