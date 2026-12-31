package com.sseomple.global.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class ProfileConfigTest {

    @ParameterizedTest
    @CsvSource({"local,true", "dev,true", "test,false"})
    void 로컬_프론트_주소는_local과_dev에서만_허용한다(String profile, boolean allowed) {
        new ApplicationContextRunner()
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .withPropertyValues("spring.profiles.active=" + profile)
                .run(context -> assertThat("http://localhost:5173"
                        .equals(context.getEnvironment().getProperty("app.cors.allowed-origins")))
                        .isEqualTo(allowed));
    }
}
