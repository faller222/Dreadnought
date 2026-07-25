package uy.com.faller.application;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.test.annotation.DirtiesContext;
import uy.com.faller.adapters.in.web.dto.NotificationRequest;
import uy.com.faller.adapters.in.web.dto.NotificationResponse;
import uy.com.faller.adapters.out.persistence.NotificationEntity;
import uy.com.faller.adapters.out.persistence.NotificationJpaRepository;
import uy.com.faller.config.AbstractIntegrationTest;
import uy.com.faller.ports.in.DispatchNotificationUseCase;
import uy.com.faller.ports.out.NotificationMessageSenderPort;
import uy.com.faller.config.messaging.RabbitMQConfig;
import uy.com.faller.domain.model.Channel;
import uy.com.faller.domain.model.NotificationStatus;
import uy.com.faller.domain.model.Priority;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static java.util.concurrent.TimeUnit.MILLISECONDS;
import static java.util.concurrent.TimeUnit.SECONDS;

@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class PublishNotificationApplicationServiceRetrySuccessIntegrationTest extends AbstractIntegrationTest {

    private static final String NOTIFICATIONS_PATH = "/api/v1/notifications";

    @MockBean
    private NotificationMessageSenderPort notificationSender;

    @MockBean
    private DispatchNotificationUseCase dispatchNotificationUseCase;

    @Autowired
    private RabbitTemplate rabbitTemplate;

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
    void shouldReturn202ImmediatelyAndPublishSuccessfullyAfterTwoRetries() {
        doThrow(new AmqpException("Fallo transitorio simulado"))
                .doThrow(new AmqpException("Fallo transitorio simulado"))
                .doAnswer(invocation -> {
                    UUID notificationId = invocation.getArgument(0);
                    rabbitTemplate.convertAndSend(
                            RabbitMQConfig.EXCHANGE_NAME,
                            RabbitMQConfig.ROUTING_KEY,
                            notificationId.toString()
                    );
                    return null;
                })
                .when(notificationSender)
                .sendNotificationCreated(any(UUID.class), any(Priority.class));

        String recipient = "retry-success@test.com";
        long startMillis = System.currentTimeMillis();

        ResponseEntity<NotificationResponse> response = postNotification(recipient);

        long elapsedMillis = System.currentTimeMillis() - startMillis;

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(elapsedMillis).isLessThan(800);
        assertThat(response.getBody()).isNotNull();
        UUID notificationId = response.getBody().id();

        await()
                .atMost(3, SECONDS)
                .pollInterval(50, MILLISECONDS)
                .untilAsserted(() ->
                        verify(notificationSender, times(3))
                                .sendNotificationCreated(any(UUID.class), any(Priority.class))
                );

        NotificationEntity entity = notificationJpaRepository.findById(notificationId)
                .orElseThrow(() -> new AssertionError("Notificación no persistida"));

        // Desde que existe un consumidor, los contextos de prueba cacheados compiten por la misma
        // cola y cualquiera puede tomar el mensaje y dejarlo en SENT. Lo que este test afirma sobre
        // el despachador es que el reintento exitoso no disparó @Recover.
        assertThat(entity.getStatus()).isNotEqualTo(NotificationStatus.FAILED);
        assertThat(entity.getAuditMetadata()).doesNotContainKey("error_reason");
    }

    private ResponseEntity<NotificationResponse> postNotification(String recipient) {
        NotificationRequest request = new NotificationRequest(
                recipient,
                Channel.LOG,
                "Asunto test",
                "Cuerpo test",
                Priority.MEDIUM,
                Map.of("source", "retry-test")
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
