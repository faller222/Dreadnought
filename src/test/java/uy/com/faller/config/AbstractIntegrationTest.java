package uy.com.faller.config;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Clase base para todas las pruebas de integración en el sistema de notificaciones distribuidas.
 * <p>
 * Proporciona contenedores livianos y aislados para PostgreSQL, RabbitMQ y Mailhog a través de
 * Testcontainers. Postgres y RabbitMQ usan {@link ServiceConnection}; Mailhog se cablea con
 * {@link DynamicPropertySource} (no hay {@code ServiceConnection} para SMTP).
 * </p>
 * <p>
 * Nota de diseño: Se utiliza el patrón de contenedores Singleton compartidos (iniciados en bloque estático)
 * en lugar de usar las anotaciones @Testcontainers y @Container. Esto evita que los contenedores se detengan
 * y reinicien con puertos dinámicos distintos entre clases de prueba independientes, previniendo fallas
 * de conexión en el pool de conexiones de Spring (HikariCP) al reutilizar el contexto cacheado de Spring.
 * </p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class AbstractIntegrationTest {

    private static final int MAILHOG_SMTP_PORT = 1025;
    private static final int MAILHOG_HTTP_PORT = 8025;

    @ServiceConnection
    protected static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @ServiceConnection
    protected static final RabbitMQContainer rabbitmq =
            new RabbitMQContainer("rabbitmq:3-management-alpine");

    /**
     * SMTP de prueba (Mailhog). Se expone también el puerto HTTP para poder verificar contra su API
     * que el correo realmente se entregó, y no solo que el estado quedó en SENT.
     * platform linux/amd64 por compatibilidad con Apple Silicon (la imagen oficial solo publica amd64).
     */
    protected static final GenericContainer<?> mailhog =
            new GenericContainer<>(DockerImageName.parse("mailhog/mailhog"))
                    .withExposedPorts(MAILHOG_SMTP_PORT, MAILHOG_HTTP_PORT)
                    .withCreateContainerCmdModifier(cmd -> cmd.withPlatform("linux/amd64"));

    static {
        postgres.start();
        rabbitmq.start();
        mailhog.start();
    }

    @DynamicPropertySource
    static void mailhogProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.mail.host", mailhog::getHost);
        registry.add("spring.mail.port", () -> mailhog.getMappedPort(MAILHOG_SMTP_PORT));
    }

    /**
     * URL base de la API HTTP de Mailhog, para inspeccionar los correos capturados.
     */
    protected static String mailhogApiUrl() {
        return "http://" + mailhog.getHost() + ":" + mailhog.getMappedPort(MAILHOG_HTTP_PORT);
    }
}
