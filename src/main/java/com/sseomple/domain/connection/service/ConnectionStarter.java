package com.sseomple.domain.connection.service;

/** 1:1 대화가 끝나면 연결 의사 확인을 시작한다. */
public interface ConnectionStarter {

    void startDecision(Long pairId);
}
