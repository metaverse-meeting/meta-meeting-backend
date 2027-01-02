/**
 * 그룹 대화 도메인. 자기소개부터 대화, 투표, 음성, 호감 선택과 결과 안내, 중도 이탈 처리까지 맡는다.
 * <br>기능 ID: G-04 ~ G-09, M-01, M-02, S-03
 * <br>제공: {@code GroupSessionStarter} - campus에 4명이 모이면 호출
 * <br>사용: {@code CampusRoomReleaser}(campus), {@code TicketService.refundTicket}(ticket),
 * {@code UserAccounts.profiles}(user)
 */
package com.sseomple.domain.group;
