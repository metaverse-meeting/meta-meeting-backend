package com.sseomple.domain.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class SignupTokenIssuerTest {

    @Test
    void 개발_서버는_가입용_토큰_서명키가_없으면_시작하지_않는다() {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("dev");

        assertThatThrownBy(() -> new SignupTokenIssuer("", environment))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("SIGNUP_TOKEN_SECRET");
    }

    @Test
    void 같은_인증번호라도_주소마다_인증용_해시가_다르다() {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("test");
        SignupTokenIssuer tokens = new SignupTokenIssuer("", environment);

        String first = tokens.emailCodeHash("first@campus.ac.kr", "000001");
        assertThat(tokens.emailCodeHash("first@campus.ac.kr", "000001")).isEqualTo(first);
        assertThat(tokens.emailCodeHash("other@campus.ac.kr", "000001")).isNotEqualTo(first);
    }
}
