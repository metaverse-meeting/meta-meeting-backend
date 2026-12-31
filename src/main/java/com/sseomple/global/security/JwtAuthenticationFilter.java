package com.sseomple.global.security;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.web.filter.OncePerRequestFilter;

/** JWT 인증 확장 지점. 지금은 인증하지 않고 요청을 그대로 넘긴다. */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        // TODO: Authorization 헤더의 액세스 토큰을 검증하고 SecurityContext에 인증 정보를 저장한다.
        chain.doFilter(request, response);
    }
}
