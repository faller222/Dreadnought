package uy.com.faller.adapters.in.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import uy.com.faller.adapters.in.web.dto.NotificationRequest;
import uy.com.faller.adapters.in.web.dto.NotificationResponse;
import uy.com.faller.config.AbstractIntegrationTest;
import uy.com.faller.config.exception.ErrorResponse;
import uy.com.faller.domain.model.Channel;
import uy.com.faller.domain.model.NotificationStatus;
import uy.com.faller.domain.model.Priority;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pruebas de integración para {@link NotificationController}.
 * Extiende de {@link AbstractIntegrationTest} para asegurar la inicialización de la infraestructura
 * real con Testcontainers (PostgreSQL y RabbitMQ) y hereda la configuración del puerto web aleatorio.
 */
class NotificationControllerIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Value("${app.security.api-key}")
    private String apiKey;

    private static final String NOTIFICATIONS_PATH = "/api/v1/notifications";

    @BeforeEach
    void setUp() {
        restTemplate.getRestTemplate().setRequestFactory(new JdkClientHttpRequestFactory());
    }

    @Test
    void shouldAcceptNotificationRequestWhenApiKeyIsValidAndPayloadIsCorrect() {
        // Given
        NotificationRequest validRequest = new NotificationRequest(
                "john.doe@example.com",
                Channel.LOG,
                "Bienvenida",
                "Hola John, tu registro fue exitoso.",
                Priority.HIGH,
                Map.of("userId", "12345")
        );

        HttpHeaders headers = new HttpHeaders();
        headers.set("X-API-KEY", apiKey);
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<NotificationRequest> entity = new HttpEntity<>(validRequest, headers);

        // When
        ResponseEntity<NotificationResponse> response = restTemplate.postForEntity(
                NOTIFICATIONS_PATH,
                entity,
                NotificationResponse.class
        );

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        NotificationResponse body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.id()).isNotNull();
        assertThat(body.status()).isEqualTo(NotificationStatus.PENDING);
        assertThat(body.recipient()).isEqualTo("john.doe@example.com");
    }

    @Test
    void shouldReturnNotificationStatusWhenIdExists() {
        NotificationRequest validRequest = new NotificationRequest(
                "status.check@example.com",
                Channel.LOG,
                "Consulta",
                "Cuerpo para consulta de estado",
                Priority.MEDIUM,
                Map.of()
        );

        HttpHeaders headers = new HttpHeaders();
        headers.set("X-API-KEY", apiKey);
        headers.setContentType(MediaType.APPLICATION_JSON);

        ResponseEntity<NotificationResponse> created = restTemplate.postForEntity(
                NOTIFICATIONS_PATH,
                new HttpEntity<>(validRequest, headers),
                NotificationResponse.class
        );
        assertThat(created.getBody()).isNotNull();
        UUID id = created.getBody().id();

        ResponseEntity<NotificationResponse> response = restTemplate.exchange(
                NOTIFICATIONS_PATH + "/" + id,
                HttpMethod.GET,
                new HttpEntity<>(headers),
                NotificationResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().id()).isEqualTo(id);
        assertThat(response.getBody().status()).isIn(
                NotificationStatus.PENDING,
                NotificationStatus.SENT,
                NotificationStatus.FAILED
        );
    }

    @Test
    void shouldReturnNotFoundWhenNotificationIdDoesNotExist() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-API-KEY", apiKey);

        ResponseEntity<String> response = restTemplate.exchange(
                NOTIFICATIONS_PATH + "/" + UUID.randomUUID(),
                HttpMethod.GET,
                new HttpEntity<>(headers),
                String.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void shouldReturnUnauthorizedWhenApiKeyIsMissing() {
        // Given
        NotificationRequest request = new NotificationRequest(
                "john.doe@example.com",
                Channel.LOG,
                "Bienvenida",
                "Cuerpo",
                Priority.MEDIUM,
                Map.of()
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<NotificationRequest> entity = new HttpEntity<>(request, headers);

        // When
        ResponseEntity<String> response = restTemplate.postForEntity(
                NOTIFICATIONS_PATH,
                entity,
                String.class
        );

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).contains("API Key inválida o ausente en el header X-API-KEY");
    }

    @Test
    void shouldReturnUnauthorizedWhenApiKeyIsInvalid() {
        // Given
        NotificationRequest request = new NotificationRequest(
                "john.doe@example.com",
                Channel.LOG,
                "Bienvenida",
                "Cuerpo",
                Priority.MEDIUM,
                Map.of()
        );

        HttpHeaders headers = new HttpHeaders();
        headers.set("X-API-KEY", "wrong-api-key");
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<NotificationRequest> entity = new HttpEntity<>(request, headers);

        // When
        ResponseEntity<String> response = restTemplate.postForEntity(
                NOTIFICATIONS_PATH,
                entity,
                String.class
        );

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).contains("API Key inválida o ausente en el header X-API-KEY");
    }

    @Test
    void shouldReturnBadRequestWhenPayloadIsInvalid() {
        // Given - Payload inválido con destinatario vacío y canal nulo
        NotificationRequest invalidRequest = new NotificationRequest(
                "   ", // recipient en blanco
                null,  // channel nulo
                "Asunto",
                "   ", // body en blanco
                Priority.LOW,
                null
        );

        HttpHeaders headers = new HttpHeaders();
        headers.set("X-API-KEY", apiKey);
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<NotificationRequest> entity = new HttpEntity<>(invalidRequest, headers);

        // When
        ResponseEntity<ErrorResponse> response = restTemplate.postForEntity(
                NOTIFICATIONS_PATH,
                entity,
                ErrorResponse.class
        );

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        ErrorResponse errorResponse = response.getBody();
        assertThat(errorResponse).isNotNull();
        assertThat(errorResponse.status()).isEqualTo(400);
        assertThat(errorResponse.message()).isEqualTo("La validación del payload ha fallado");
        assertThat(errorResponse.errors()).isNotEmpty();

        // Verificar detalles específicos de los campos fallidos
        assertThat(errorResponse.errors())
                .anyMatch(err -> err.field().equals("recipient") && err.message().contains("destinatario"))
                .anyMatch(err -> err.field().equals("channel") && err.message().contains("canal"))
                .anyMatch(err -> err.field().equals("body") && err.message().contains("cuerpo"));
    }

    @Test
    void shouldReturnStructuredBadRequestWhenChannelValueDoesNotExist() {
        // El valor no mapea a ningún literal del enum, así que falla en la deserialización,
        // antes de llegar a Bean Validation. Aun así debe respetarse el contrato de error.
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-API-KEY", apiKey);
        headers.setContentType(MediaType.APPLICATION_JSON);

        String payloadWithUnknownChannel = """
                {"recipient":"john.doe@example.com","channel":"SMS","subject":"Asunto","body":"Cuerpo"}
                """;

        ResponseEntity<ErrorResponse> response = restTemplate.postForEntity(
                NOTIFICATIONS_PATH,
                new HttpEntity<>(payloadWithUnknownChannel, headers),
                ErrorResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(400);
    }

    @Test
    void shouldReturnStructuredBadRequestWhenBodyIsNotValidJson() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-API-KEY", apiKey);
        headers.setContentType(MediaType.APPLICATION_JSON);

        ResponseEntity<ErrorResponse> response = restTemplate.postForEntity(
                NOTIFICATIONS_PATH,
                new HttpEntity<>("{\"recipient\":", headers),
                ErrorResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(400);
    }

    @Test
    void shouldReturnUnauthorizedUsingTheSameErrorContractAsTheRestOfTheApi() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        ResponseEntity<ErrorResponse> response = restTemplate.postForEntity(
                NOTIFICATIONS_PATH,
                new HttpEntity<>("{}", headers),
                ErrorResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(401);
        assertThat(response.getBody().timestamp()).isNotNull();
        assertThat(response.getBody().message()).contains("API Key inválida o ausente");
    }

    @Test
    void shouldReturnStructuredBadRequestWhenIdIsNotAValidUuid() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-API-KEY", apiKey);

        ResponseEntity<ErrorResponse> response = restTemplate.exchange(
                NOTIFICATIONS_PATH + "/no-es-un-uuid",
                HttpMethod.GET,
                new HttpEntity<>(headers),
                ErrorResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message()).contains("id");
    }

    @Test
    void shouldExposeHealthEndpointWithoutApiKeyForOrchestratorProbes() {
        ResponseEntity<String> response = restTemplate.getForEntity("/actuator/health", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("UP");
    }

    @Test
    void shouldAcceptServiceChannelWhenWebhookRecipientIsProvided() {
        // URL local inválida a propósito: este test solo afirma la aceptación HTTP (202),
        // no la entrega. El despacho fallará en background sin depender de Internet.
        NotificationRequest serviceRequest = new NotificationRequest(
                "http://127.0.0.1:1/webhook",
                Channel.SERVICE,
                "Webhook",
                "Payload de prueba SERVICE",
                Priority.HIGH,
                Map.of("source", "controller-it")
        );

        HttpHeaders headers = new HttpHeaders();
        headers.set("X-API-KEY", apiKey);
        headers.setContentType(MediaType.APPLICATION_JSON);

        ResponseEntity<NotificationResponse> response = restTemplate.postForEntity(
                NOTIFICATIONS_PATH,
                new HttpEntity<>(serviceRequest, headers),
                NotificationResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().channel()).isEqualTo(Channel.SERVICE);
        assertThat(response.getBody().status()).isEqualTo(NotificationStatus.PENDING);
    }

    @Test
    void shouldReturnBadRequestWhenChannelIsUnknown() {
        // LOG/EMAIL/SERVICE ya tienen procesador: el fail-fast queda para valores fuera del enum.
        String unknownChannelJson = """
                {
                  "recipient": "john.doe@example.com",
                  "channel": "PUSH",
                  "subject": "Registro",
                  "body": "Canal inexistente en el dominio",
                  "priority": "HIGH"
                }
                """;

        HttpHeaders headers = new HttpHeaders();
        headers.set("X-API-KEY", apiKey);
        headers.setContentType(MediaType.APPLICATION_JSON);

        ResponseEntity<ErrorResponse> response = restTemplate.postForEntity(
                NOTIFICATIONS_PATH,
                new HttpEntity<>(unknownChannelJson, headers),
                ErrorResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
    }
}
