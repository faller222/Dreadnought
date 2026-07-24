package uy.com.faller.config;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;

/**
 * Clase base para todas las pruebas de integración en el sistema de notificaciones distribuidas.
 * <p>
 * Proporciona contenedores livianos y aislados para PostgreSQL y RabbitMQ a través de Testcontainers
 * y autogestiona la configuración de conexiones mediante {@link ServiceConnection} de Spring Boot 3.1+.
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

    @ServiceConnection
    protected static final PostgreSQLContainer<?> postgres = 
            new PostgreSQLContainer<>("postgres:16-alpine");

    @ServiceConnection
    protected static final RabbitMQContainer rabbitmq = 
            new RabbitMQContainer("rabbitmq:3-management-alpine");

    static {
        postgres.start();
        rabbitmq.start();
    }
}
