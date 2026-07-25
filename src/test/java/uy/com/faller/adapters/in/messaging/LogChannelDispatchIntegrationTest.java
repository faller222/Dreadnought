package uy.com.faller.adapters.in.messaging;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.test.annotation.DirtiesContext;
import uy.com.faller.adapters.in.web.dto.NotificationRequest;
import uy.com.faller.adapters.in.web.dto.NotificationResponse;
import uy.com.faller.adapters.out.persistence.NotificationEntity;
import uy.com.faller.adapters.out.persistence.NotificationJpaRepository;
import uy.com.faller.config.AbstractIntegrationTest;
import uy.com.faller.domain.model.Channel;
import uy.com.faller.domain.model.NotificationStatus;
import uy.com.faller.domain.model.Priority;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static java.util.concurrent.TimeUnit.MILLISECONDS;
import static java.util.concurrent.TimeUnit.SECONDS;

@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class LogChannelDispatchIntegrationTest extends AbstractIntegrationTest {

    private static final String NOTIFICATIONS_PATH = "/api/v1/notifications";

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private NotificationJpaRepository notificationJpaRepository;

    @Value("${app.security.api-key}")
    private String apiKey;

    @BeforeEach
    void setUp() {
        restTemplate.getRestTemplate().setRequestFactory(new JdkClientHttpRequestFactory());
    }

    @Test
    void shouldMarkLogNotificationAsSentAfterConsumerDispatch() {
        ResponseEntity<NotificationResponse> response = postLogNotification("log-dispatch@test.com");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(response.getBody()).isNotNull();
        UUID notificationId = response.getBody().id();

        await()
                .atMost(5, SECONDS)
                .pollInterval(100, MILLISECONDS)
                .untilAsserted(() -> {
                    NotificationEntity entity = notificationJpaRepository.findById(notificationId)
                            .orElseThrow(() -> new AssertionError("Notificación no persistida"));
                    assertThat(entity.getStatus()).isEqualTo(NotificationStatus.SENT);
                });
    }

    private ResponseEntity<NotificationResponse> postLogNotification(String recipient) {
        NotificationRequest request = new NotificationRequest(
                recipient,
                Channel.LOG,
                "Asunto LOG",
                "Cuerpo entregado por canal LOG",
                Priority.HIGH,
                Map.of("source", "log-dispatch-test")
        );

        HttpHeaders headers = new HttpHeaders();
        headers.set("X-API-KEY", apiKey);
        headers.setContentType(MediaType.APPLICATION_JSON);

        return restTemplate.postForEntity(
                NOTIFICATIONS_PATH,
                new HttpEntity<>(request, headers),
                NotificationResponse.class
        );
    }
}
