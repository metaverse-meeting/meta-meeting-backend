package com.sseomple.global.security;

import java.util.Arrays;

import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;

import io.swagger.v3.oas.models.PathItem.HttpMethod;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearerAuth";

    @Bean
    OpenApiCustomizer authenticationAndErrors() {
        return api -> {
            var components = api.getComponents();
            components.addSecuritySchemes(BEARER, new SecurityScheme()
                    .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")
                    .description("로그인 또는 온보딩에서 받은 accessToken 값만 입력하세요."));
            components.addSchemas("ApiFailure", new ObjectSchema()
                    .addProperty("success", new Schema<Boolean>().type("boolean").example(false))
                    .addProperty("data", new ObjectSchema().nullable(true))
                    .addProperty("error", new Schema<>().$ref("#/components/schemas/ErrorResponse")));
            api.getPaths().forEach((path, item) -> item.readOperationsMap().forEach((method, operation) -> {
                boolean anonymous = method == HttpMethod.GET && Arrays.asList(SecurityConfig.PUBLIC_GET).contains(path)
                        || method == HttpMethod.POST && Arrays.asList(SecurityConfig.PUBLIC_POST).contains(path);
                if (!anonymous) {
                    operation.addSecurityItem(new SecurityRequirement().addList(BEARER));
                }
                var responses = operation.getResponses();
                if (!anonymous || path.startsWith("/api/v1/auth/") && !path.contains("/email/")) {
                    responses.addApiResponse("401", error(401));
                }
                if (operation.getRequestBody() != null || operation.getParameters() != null) {
                    responses.addApiResponse("400", error(400));
                }
                int[] additional = switch (path) {
                    case "/api/v1/auth/email/code" -> new int[]{429, 503};
                    case "/api/v1/auth/signup", "/api/v1/auth/onboarding" -> new int[]{403, 409};
                    case "/api/v1/events/current", "/api/v1/questions/{questionId}" -> new int[]{404};
                    case "/api/v1/events/current/entry" -> method == HttpMethod.POST
                            ? new int[]{403, 409} : new int[]{403};
                    case "/api/v1/events/current/entry/microphone" -> new int[]{403};
                    case "/api/v1/users/me" -> method == HttpMethod.PATCH ? new int[]{409} : new int[0];
                    case "/api/v1/pair-sessions/{pairId}/decision" -> new int[]{403, 404, 409};
                    case "/api/v1/group-sessions/{sessionId}" -> new int[]{403, 404};
                    case "/api/v1/reports" -> new int[]{404};
                    default -> new int[0];
                };
                for (int status : additional) {
                    responses.addApiResponse(Integer.toString(status), error(status));
                }
            }));
        };
    }

    private static ApiResponse error(int status) {
        return new ApiResponse().description(HttpStatus.valueOf(status).getReasonPhrase()).content(new Content()
                .addMediaType("application/json", new MediaType().schema(new Schema<>().$ref("#/components/schemas/ApiFailure"))));
    }
}
