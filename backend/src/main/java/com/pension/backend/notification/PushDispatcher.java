package com.pension.backend.notification;

import lombok.extern.slf4j.Slf4j;
import nl.martijndwars.webpush.AbstractPushService;
import nl.martijndwars.webpush.Encoding;
import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.Utils;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.Security;
import java.time.Duration;

@Slf4j
@Component
class PushDispatcher {
    private final PushSubscriptionRepository subscriptions;
    private final TaskExecutor executor;
    private final Encoder encoder;
    private final String publicKey;
    private final HttpClient client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER)
            .connectTimeout(Duration.ofSeconds(4)).build();

    PushDispatcher(PushSubscriptionRepository subscriptions,
                   @Qualifier("applicationTaskExecutor") TaskExecutor executor,
                   @Value("${VAPID_PUBLIC_KEY:}") String publicKey,
                   @Value("${VAPID_PRIVATE_KEY:}") String privateKey,
                   @Value("${VAPID_SUBJECT:}") String subject) {
        this.subscriptions = subscriptions;
        this.executor = executor;
        this.encoder = configure(publicKey, privateKey, subject);
        this.publicKey = encoder == null ? null : publicKey;
    }

    String publicKey() {
        return publicKey;
    }

    private static Encoder configure(String key, String secret, String subject) {
        if (key.isBlank() || secret.isBlank() || subject.isBlank()) return null;
        try {
            URI contact = URI.create(subject);
            if (!("mailto".equals(contact.getScheme()) && contact.getSchemeSpecificPart().contains("@")
                    || "https".equals(contact.getScheme()) && contact.getHost() != null)) {
                throw new IllegalArgumentException();
            }
            if (Security.getProvider("BC") == null) Security.addProvider(new BouncyCastleProvider());
            Encoder encoder = new Encoder(key, secret, subject);
            if (!Utils.verifyKeyPair(encoder.getPrivateKey(), encoder.getPublicKey())) {
                throw new IllegalArgumentException();
            }
            return encoder;
        } catch (GeneralSecurityException | RuntimeException e) {
            log.warn("VAPID 설정이 올바르지 않아 예약 알림을 사용하지 않습니다.");
            return null;
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onReservation(ReservationPushEvent event) {
        if (encoder == null) return;
        try {
            executor.execute(() -> dispatch(event));
        } catch (RuntimeException e) {
            log.warn("예약 알림 작업을 등록하지 못했습니다.");
        }
    }

    private void dispatch(ReservationPushEvent event) {
        try {
            for (PushSubscription subscription : subscriptions.findAll()) {
                try {
                    HttpRequest request = encoder.request(subscription, event);
                    int status = client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
                    if (status == 404 || status == 410) {
                        subscriptions.deleteById(subscription.getEndpointHash());
                    } else if (status / 100 != 2) {
                        log.warn("예약 알림 전송이 거절되었습니다. HTTP {}", status);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (Exception e) {
                    // 구독 주소와 인증 정보가 예외에 포함될 수 있다.
                    log.warn("예약 알림을 전송하지 못했습니다.");
                }
            }
        } catch (RuntimeException e) {
            log.warn("예약 알림 구독을 조회하지 못했습니다.");
        }
    }

    static final class Encoder extends AbstractPushService<Encoder> {
        Encoder(String key, String secret, String subject) throws GeneralSecurityException {
            super(key, secret, subject);
        }

        HttpRequest request(PushSubscription subscription, ReservationPushEvent event) throws Exception {
            URI uri = AdminPushController.validateEndpoint(subscription.getEndpoint());
            String payload = "{\"type\":\"" + event.type() + "\",\"id\":" + event.id() + "}";
            Notification notification = new Notification(subscription.getEndpoint(), subscription.getP256dh(),
                    subscription.getAuth(), payload.getBytes(StandardCharsets.UTF_8), 3600);
            var encrypted = prepareRequest(notification, Encoding.AES128GCM);
            var builder = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(8));
            encrypted.getHeaders().forEach(builder::header);
            return builder.POST(HttpRequest.BodyPublishers.ofByteArray(encrypted.getBody())).build();
        }
    }
}
