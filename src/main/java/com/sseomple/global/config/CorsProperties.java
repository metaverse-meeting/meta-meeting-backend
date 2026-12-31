package com.sseomple.global.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** 허용할 프론트 주소. 설정하지 않은 프로필에서는 다른 출처의 요청을 허용하지 않는다. */
@ConfigurationProperties("app.cors")
public record CorsProperties(@DefaultValue List<String> allowedOrigins) {
}
