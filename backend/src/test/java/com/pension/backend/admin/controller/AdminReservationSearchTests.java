package com.pension.backend.admin.controller;

import com.pension.backend.global.config.CorsConfig;
import com.pension.backend.global.security.JwtAuthenticationFilter;
import com.pension.backend.global.security.JwtProvider;
import com.pension.backend.global.security.SecurityConfig;
import com.pension.backend.reservation.controller.ReservationController;
import com.pension.backend.reservation.dto.AdminReservationPageResponse;
import com.pension.backend.reservation.service.ReservationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

// DB 없이 실제 HTTP 요청으로 예약 검색 API의 경로와 인증을 확인
@SpringBootTest(
        classes = AdminReservationSearchTests.TestApp.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.autoconfigure.exclude="
                        + "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,"
                        + "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration,"
                        + "org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration",
                "jwt.secret=test-only-secret-test-only-secret-test"
        }
)
class AdminReservationSearchTests {

    private static final String ADMIN_SEARCH =
            "/api/v1/admin/reservations/search?page=0&size=20";

    @Configuration
    @EnableAutoConfiguration
    @Import({
            AdminReservationController.class,
            ReservationController.class,
            SecurityConfig.class,
            CorsConfig.class,
            JwtAuthenticationFilter.class,
            JwtProvider.class
    })
    static class TestApp {
    }

    @MockitoBean
    private ReservationService reservationService;

    @Autowired
    private JwtProvider jwtProvider;

    @Value("${local.server.port}")
    private int port;

    @Test
    void 관리자_인증_없이_알림_정보를_조회할_수_없다() throws Exception {
        assertEquals(401, get("/api/v1/admin/alerts", null));
        assertEquals(401, get("/api/v1/admin/push/key", null));
    }

    @Test
    void 토큰이_없으면_401을_반환한다() throws Exception {
        assertEquals(401, get(ADMIN_SEARCH, null));
        verifyNoInteractions(reservationService);
    }

    @Test
    void 관리자_토큰이_있으면_검색_결과를_반환한다() throws Exception {
        when(reservationService.searchAdminReservations(
                any(), any(), any(), anyInt(), anyInt()
        )).thenReturn(new AdminReservationPageResponse(Page.empty()));

        assertEquals(200, get(ADMIN_SEARCH, jwtProvider.createToken("admin")));
    }

    @Test
    void 사용자_경로에서는_예약을_검색할_수_없다() throws Exception {
        assertNotEquals(200, get("/api/v1/reservations/search", null));
        verifyNoInteractions(reservationService);
    }

    private int get(String path, String token) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(
                URI.create("http://localhost:" + port + path)
        );
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(
                    request.build(),
                    HttpResponse.BodyHandlers.discarding()
            ).statusCode();
        }
    }
}
