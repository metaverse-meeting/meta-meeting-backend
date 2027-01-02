package com.sseomple.domain.connection.service;

import java.util.Map;

record ConnectionResult(long recipientId, Map<String, ?> data) {
}
