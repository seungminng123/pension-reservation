package com.pension.backend.notification;

import lombok.RequiredArgsConstructor;
import nl.martijndwars.webpush.Utils;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.security.GeneralSecurityException;
import java.util.Base64;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/admin/push")
@RequiredArgsConstructor
class AdminPushController {
    private static final Set<String> HOSTS = Set.of(
            "fcm.googleapis.com", "updates.push.services.mozilla.com",
            "web.push.apple.com"
    );
    private final PushSubscriptionRepository subscriptions;
    private final PushDispatcher dispatcher;

    record KeyResponse(String publicKey) {}
    record RegisterRequest(String endpoint, String p256dh, String auth) {}
    record RemoveRequest(String endpoint) {}

    @GetMapping("/key")
    KeyResponse key() {
        return new KeyResponse(dispatcher.publicKey());
    }

    @PostMapping("/subscriptions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void subscribe(@RequestBody RegisterRequest request) {
        if (dispatcher.publicKey() == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        }
        validateEndpoint(request.endpoint());
        try {
            byte[] key = decode(request.p256dh(), 65);
            if (key[0] != 4) throw new IllegalArgumentException();
            Utils.loadPublicKey(request.p256dh());
            decode(request.auth(), 16);
        } catch (GeneralSecurityException | RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "알림 인증 정보가 올바르지 않습니다.");
        }
        subscriptions.save(new PushSubscription(request.endpoint(), request.p256dh(), request.auth()));
    }

    private static byte[] decode(String value, int length) {
        if (value == null || value.length() > 88) throw new IllegalArgumentException();
        byte[] bytes = Base64.getUrlDecoder().decode(value);
        if (bytes.length != length) throw new IllegalArgumentException();
        return bytes;
    }

    @PostMapping("/unsubscribe")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void unsubscribe(@RequestBody RemoveRequest request) {
        validateEndpoint(request.endpoint());
        subscriptions.deleteById(PushSubscription.hash(request.endpoint()));
    }

    static URI validateEndpoint(String endpoint) {
        if (endpoint != null && endpoint.length() <= 2048) {
            try {
                URI uri = URI.create(endpoint);
                String host = uri.getHost();
                if ("https".equals(uri.getScheme()) && host != null
                        && (HOSTS.contains(host) || host.endsWith(".notify.windows.com"))
                        && uri.getRawUserInfo() == null && uri.getPort() == -1
                        && uri.getFragment() == null && uri.getRawPath().length() > 1) {
                    return uri;
                }
            } catch (IllegalArgumentException ignored) {
                // 요청 URL을 예외 메시지에 포함하지 않는다.
            }
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "지원하지 않는 알림 주소입니다.");
    }
}
