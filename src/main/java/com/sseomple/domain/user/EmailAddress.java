package com.sseomple.domain.user;

import java.util.Locale;

public record EmailAddress(String value, String domain) {

    public static EmailAddress from(String address) {
        int domainStart = address.lastIndexOf('@') + 1;
        String domain = address.substring(domainStart).toLowerCase(Locale.ROOT);
        // 학교 메일 서버가 구분할 수 있는 사용자 이름은 그대로 둔다.
        return new EmailAddress(address.substring(0, domainStart) + domain, domain);
    }
}
