package uy.com.faller.config;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Clase base para todas las pruebas de integración en el sistema de notificaciones distribuidas.
 * <p>
 * Proporciona contenedores livianos y aislados para PostgreSQL y RabbitMQ a través de Testcontainers
 * y autogestiona la configuración de conexiones mediante {@link ServiceConnection} de Spring Boot 3.1+.
 * </p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
public abstract class AbstractIntegrationTest {

    @Container
    @ServiceConnection
    protected static final PostgreSQLContainer<?> postgres = 
            new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    @ServiceConnection
    protected static final RabbitMQContainer rabbitmq = 
            new RabbitMQContainer("rabbitmq:3-management-alpine");
}
