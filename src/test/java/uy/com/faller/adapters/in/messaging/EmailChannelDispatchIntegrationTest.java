package uy.com.faller.adapters.in.messaging;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.web.client.RestTemplate;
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

import static java.util.concurrent.TimeUnit.MILLISECONDS;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * IT del canal EMAIL: POST → Rabbit → consumer → SMTP (Mailhog en Testcontainers) → SENT.
 * Espejo de {@link LogChannelDispatchIntegrationTest}.
 */
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class EmailChannelDispatchIntegrationTest extends AbstractIntegrationTest {

    private static final String NOTIFICATIONS_PATH = "/api/v1/notifications";
    private static final String SUBJECT = "Asunto EMAIL";

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private NotificationJpaRepository notificationJpaRepository;

    @Value("${app.security.api-key}")
    private String apiKey;

    private final RestTemplate mailhogClient = new RestTemplate();

    @BeforeEach
    void setUp() {
        restTemplate.getRestTemplate().setRequestFactory(new JdkClientHttpRequestFactory());
    }

    @Test
    void shouldMarkEmailNotificationAsSentAfterConsumerDispatch() {
        String recipient = "email-dispatch@test.com";

        ResponseEntity<NotificationResponse> response = postEmailNotification(recipient);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(response.getBody()).isNotNull();
        UUID notificationId = response.getBody().id();

        await()
                .atMost(15, SECONDS)
                .pollInterval(100, MILLISECONDS)
                .untilAsserted(() -> {
                    NotificationEntity entity = notificationJpaRepository.findById(notificationId)
                            .orElseThrow(() -> new AssertionError("Notificación no persistida"));
                    assertThat(entity.getStatus()).isEqualTo(NotificationStatus.SENT);
                });
    }

    @Test
    void shouldDeliverTheEmailToTheSmtpServerWithSubjectAndRecipient() {
        String recipient = "email-delivery@test.com";

        assertThat(postEmailNotification(recipient).getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);

        // El estado SENT solo prueba que el envío no lanzó; esto verifica que el correo llegó de verdad.
        await()
                .atMost(15, SECONDS)
                .pollInterval(200, MILLISECONDS)
                .untilAsserted(() -> {
                    String capturedMessages = mailhogClient.getForObject(
                            mailhogApiUrl() + "/api/v2/messages", String.class);

                    assertThat(capturedMessages)
                            .contains(recipient)
                            .contains(SUBJECT)
                            .contains("noreply@dreadnought.local");
                });
    }

    private ResponseEntity<NotificationResponse> postEmailNotification(String recipient) {
        NotificationRequest request = new NotificationRequest(
                recipient,
                Channel.EMAIL,
                SUBJECT,
                "Cuerpo entregado por canal EMAIL vía SMTP",
                Priority.HIGH,
                Map.of("source", "email-dispatch-test")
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
