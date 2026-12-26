package com.pension.backend.notification;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class PushSubscription {
    // 긴 URL의 인덱스 크기 제한과 대소문자 구분 문제를 피한다.
    @Id
    @Column(length = 64)
    private String endpointHash;
    @Column(nullable = false, length = 2048)
    private String endpoint;
    @Column(nullable = false, length = 100)
    private String p256dh;
    @Column(nullable = false, length = 32)
    private String auth;

    PushSubscription(String endpoint, String p256dh, String auth) {
        this.endpointHash = hash(endpoint);
        this.endpoint = endpoint;
        this.p256dh = p256dh;
        this.auth = auth;
    }

    static String hash(String endpoint) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(endpoint.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
