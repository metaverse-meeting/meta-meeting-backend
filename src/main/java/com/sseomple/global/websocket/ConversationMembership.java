package com.sseomple.global.websocket;

/** 그룹·1:1 대화 도메인이 현재 참가자를 판정한다. 구현이 없는 대화는 구독할 수 없다. */
public interface ConversationMembership {

    enum Kind {
        GROUP, PAIR
    }

    boolean includes(Kind kind, long conversationId, long userId);
}
