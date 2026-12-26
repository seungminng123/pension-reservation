package com.pension.backend.notification;

import nl.martijndwars.webpush.Utils;
import org.bouncycastle.jce.interfaces.ECPrivateKey;
import org.bouncycastle.jce.interfaces.ECPublicKey;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.security.KeyPairGenerator;
import java.security.Security;
import java.security.spec.ECGenParameterSpec;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PushDispatcherTests {
    @Test
    void rejectsNonProviderEndpoints() {
        for (String url : new String[]{"http://fcm.googleapis.com/a", "https://localhost/a",
                "https://fcm.googleapis.com.example.org/a", "https://example.org@fcm.googleapis.com/a",
                "https://web.push.apple.com:8443/a", "https://127.0.0.1/a"}) {
            assertThrows(ResponseStatusException.class, () -> AdminPushController.validateEndpoint(url));
        }
    }

    @Test
    void disabledWithoutKeys() {
        var repository = mock(PushSubscriptionRepository.class);
        var dispatcher = new PushDispatcher(repository, Runnable::run, "", "", "");
        assertNull(dispatcher.publicKey());
        dispatcher.onReservation(new ReservationPushEvent("PENDING", 1L));
        verifyNoInteractions(repository);
    }

    @Test
    void preparesEncryptedSignedRequestWithoutSending() throws Exception {
        if (Security.getProvider("BC") == null) Security.addProvider(new BouncyCastleProvider());
        var generator = KeyPairGenerator.getInstance("EC", "BC");
        generator.initialize(new ECGenParameterSpec("secp256r1"));
        var server = generator.generateKeyPair();
        var device = generator.generateKeyPair();
        var base64 = Base64.getUrlEncoder().withoutPadding();
        var encoder = new PushDispatcher.Encoder(
                base64.encodeToString(Utils.encode((ECPublicKey) server.getPublic())),
                base64.encodeToString(Utils.encode((ECPrivateKey) server.getPrivate())),
                "mailto:test@example.org");
        var deviceKey = base64.encodeToString(Utils.encode((ECPublicKey) device.getPublic()));
        var subscription = new PushSubscription("https://fcm.googleapis.com/fcm/send/test",
                deviceKey, base64.encodeToString(new byte[16]));
        var repository = mock(PushSubscriptionRepository.class);
        var dispatcher = new PushDispatcher(repository, Runnable::run,
                base64.encodeToString(Utils.encode((ECPublicKey) server.getPublic())),
                base64.encodeToString(Utils.encode((ECPrivateKey) server.getPrivate())),
                "mailto:test@example.org");
        var controller = new AdminPushController(repository, dispatcher);
        assertNotNull(controller.key().publicKey());
        controller.subscribe(new AdminPushController.RegisterRequest(
                subscription.getEndpoint(), deviceKey, subscription.getAuth()));
        verify(repository).save(argThat(saved -> saved.getEndpointHash().equals(subscription.getEndpointHash())));
        controller.unsubscribe(new AdminPushController.RemoveRequest(subscription.getEndpoint()));
        verify(repository).deleteById(subscription.getEndpointHash());
        var request = encoder.request(subscription, new ReservationPushEvent("CANCEL_REQUESTED", 24L));
        assertEquals("POST", request.method());
        assertEquals("aes128gcm", request.headers().firstValue("Content-Encoding").orElseThrow());
        assertTrue(request.headers().firstValue("Authorization").orElseThrow().startsWith("vapid "));
        assertTrue(request.bodyPublisher().orElseThrow().contentLength() > 100);
    }
}
