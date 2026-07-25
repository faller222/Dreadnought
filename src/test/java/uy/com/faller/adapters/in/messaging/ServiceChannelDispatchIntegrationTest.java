package uy.com.faller.adapters.in.messaging;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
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
import uy.com.faller.adapters.in.web.dto.NotificationRequest;
import uy.com.faller.adapters.in.web.dto.NotificationResponse;
import uy.com.faller.adapters.out.persistence.NotificationEntity;
import uy.com.faller.adapters.out.persistence.NotificationJpaRepository;
import uy.com.faller.config.AbstractIntegrationTest;
import uy.com.faller.domain.model.Channel;
import uy.com.faller.domain.model.NotificationStatus;
import uy.com.faller.domain.model.Priority;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static java.util.concurrent.TimeUnit.MILLISECONDS;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * IT del canal SERVICE: POST → Rabbit → consumer → HTTP POST (webhook) → SENT.
 * Espejo de {@link EmailChannelDispatchIntegrationTest}. El receptor es un {@link HttpServer}
 * embebido en el JVM de prueba (sin dependencia extra); en Compose el balde visual es webhook-tester.
 */
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ServiceChannelDispatchIntegrationTest extends AbstractIntegrationTest {

    private static final String NOTIFICATIONS_PATH = "/api/v1/notifications";
    private static final String BODY = "Cuerpo entregado por canal SERVICE vía HTTP POST";

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private NotificationJpaRepository notificationJpaRepository;

    @Value("${app.security.api-key}")
    private String apiKey;

    private HttpServer webhookServer;
    private final AtomicReference<String> capturedBody = new AtomicReference<>();

    @BeforeEach
    void setUp() throws IOException {
        restTemplate.getRestTemplate().setRequestFactory(new JdkClientHttpRequestFactory());
        capturedBody.set(null);
        webhookServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        webhookServer.createContext("/webhook", exchange -> {
            byte[] bytes = exchange.getRequestBody().readAllBytes();
            capturedBody.set(new String(bytes, StandardCharsets.UTF_8));
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        webhookServer.start();
    }

    @AfterEach
    void tearDown() {
        if (webhookServer != null) {
            webhookServer.stop(0);
        }
    }

    @Test
    void shouldMarkServiceNotificationAsSentAfterConsumerDispatch() {
        String webhookUrl = webhookUrl();

        ResponseEntity<NotificationResponse> response = postServiceNotification(webhookUrl);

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
    void shouldDeliverTheBodyToTheWebhookEndpoint() {
        assertThat(postServiceNotification(webhookUrl()).getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);

        // SENT solo prueba que el POST no lanzó; esto verifica que el body llegó al receptor.
        await()
                .atMost(15, SECONDS)
                .pollInterval(100, MILLISECONDS)
                .untilAsserted(() -> assertThat(capturedBody.get()).isEqualTo(BODY));
    }

    private String webhookUrl() {
        int port = webhookServer.getAddress().getPort();
        return "http://127.0.0.1:" + port + "/webhook";
    }

    private ResponseEntity<NotificationResponse> postServiceNotification(String recipientUrl) {
        NotificationRequest request = new NotificationRequest(
                recipientUrl,
                Channel.SERVICE,
                "Asunto SERVICE",
                BODY,
                Priority.HIGH,
                Map.of("source", "service-dispatch-test")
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
