package com.sseomple.global.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import com.sseomple.IntegrationTest;

@IntegrationTest
class SecurityConfigTest {

    @Autowired
    MockMvc mockMvc;

    @ParameterizedTest
    @ValueSource(strings = {"/actuator/health", "/v3/api-docs", "/swagger-ui/index.html"})
    void 헬스체크와_Swagger는_인증_없이_열린다(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/users/me", "/actuator/env"})
    void 그_외_경로는_공통_형식의_401을_받고_세션을_만들지_않는다(String path) throws Exception {
        mockMvc.perform(get(path))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data").isEmpty())
                .andExpect(jsonPath("$.error.code").value("INVALID_TOKEN"))
                .andExpect(request().sessionAttributeDoesNotExist("SPRING_SECURITY_CONTEXT"))
                .andExpect(header().doesNotExist("Set-Cookie"));
    }

    @Test
    void Swagger에서_공개_API와_Bearer_인증_API의_응답을_구분한다() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.components.schemas.ErrorResponse.properties.code").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/onboarding'].post.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/auth/signup'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/signup'].post.responses['200']").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/auth/email/code'].post.responses['429']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/events/current'].get.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/events/current/entry'].get.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.paths['/api/v1/users/me'].get.responses['401']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/users/me'].patch.security[0].bearerAuth").isArray());
    }

    @Test
    @WithMockUser
    void 없는_경로는_공통_형식의_404를_받는다() throws Exception {
        mockMvc.perform(get("/api/v1/none"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void 허용한_출처만_CORS를_통과한다() throws Exception {
        mockMvc.perform(options("/api/v1/users/me")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "PATCH"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
        mockMvc.perform(options("/api/v1/users/me")
                        .header("Origin", "http://evil.example")
                        .header("Access-Control-Request-Method", "PATCH"))
                .andExpect(status().isForbidden());
    }
}
