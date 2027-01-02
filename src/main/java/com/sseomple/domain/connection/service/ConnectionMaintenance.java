package com.sseomple.domain.connection.service;

import java.time.LocalDateTime;
import java.time.ZoneId;

import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.sseomple.domain.connection.repository.ConnectionDecisionRepository;
import com.sseomple.domain.connection.repository.ConnectionRecords;

import lombok.RequiredArgsConstructor;

@Component
@EnableScheduling
@RequiredArgsConstructor
class ConnectionMaintenance {

    private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");

    private final ConnectionDecisionRepository decisions;
    private final ConnectionRecords records;
    private final ConnectionDecisions service;

    @Scheduled(fixedDelay = 1_000)
    public void finishExpiredDecisions() {
        for (long pairId : decisions.findDuePairIds(LocalDateTime.now(KOREA), PageRequest.of(0, 100))) {
            service.expire(pairId);
        }
    }

    @Scheduled(fixedDelay = 60_000)
    public void clearExpiredInstagramIds() {
        records.clearExpiredInstagramIds(LocalDateTime.now(KOREA));
    }
}
