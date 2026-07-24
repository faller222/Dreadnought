package uy.com.faller.config;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test de humo de infraestructura.
 * <p>
 * Valida de forma aislada que la infraestructura de Docker, Testcontainers
 * y la autoconfiguración de {@link org.springframework.boot.testcontainers.service.connection.ServiceConnection}
 * funcionan correctamente antes de implementar cualquier adaptador de persistencia o mensajería.
 * </p>
 */
class InfrastructureSmokeTest extends AbstractIntegrationTest {

    @Test
    void postgresContainerShouldBeRunningAndHealthy() {
        assertThat(postgres).isNotNull();
        assertThat(postgres.isRunning()).isTrue();
        assertThat(postgres.getDatabaseName()).isEqualTo("test");
    }

    @Test
    void rabbitmqContainerShouldBeRunningAndHealthy() {
        assertThat(rabbitmq).isNotNull();
        assertThat(rabbitmq.isRunning()).isTrue();
        assertThat(rabbitmq.getAmqpPort()).isGreaterThan(0);
    }
}
