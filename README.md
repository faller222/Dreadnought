# Servicio de Notificaciones Distribuido


## 🚀 Cómo levantar el proyecto

Para compilar y levantar la aplicación en una máquina limpia sin necesidad de tener instalados Java ni Maven localmente, sigue estos pasos:

1.  **Clonar el repositorio** (si no lo has hecho ya):
    ```bash
    git clone <url-del-repositorio>
    cd Dreadnought
    ```

2.  **Construir y levantar el contenedor**:
    Ejecuta el siguiente comando en la raíz del proyecto para descargar las dependencias, compilar la aplicación dentro de la etapa `builder` de Docker, y levantar el servicio en segundo plano:
    ```bash
    docker-compose up --build -d
    ```

3.  **Verificar el estado del servicio**:
    Puedes comprobar que el contenedor está corriendo correctamente con:
    ```bash
    docker-compose ps
    ```
    Y consultar los logs de inicio de Spring Boot:
    ```bash
    docker-compose logs -f notification-service
    ```

4.  **Acceder a la aplicación**:
    La aplicación estará disponible y expuesta en el puerto local `8080`:
    *   API: `http://localhost:8080/api/v1/notifications`
    *   Health: `http://localhost:8080/actuator/health` (público, sin API Key: es la sonda que consumen los orquestadores)
    *   Swagger UI: `http://localhost:8080/swagger-ui/index.html`
    *   OpenAPI JSON: `http://localhost:8080/v3/api-docs`

5.  **Detener el servicio**:
    Para apagar el contenedor y limpiar los recursos asociados:
    ```bash
    docker-compose down
    ```

## 🛠️ Stack Tecnológico e Infraestructura

### Precondiciones

Para compilar, ejecutar y testear este servicio de forma local, se requieren las siguientes herramientas instaladas en el sistema operativo:

*   **Java 21**: JDK recomendado para aprovechar las características modernas del lenguaje.
*   **Maven 3.9+**: Gestor de dependencias y herramienta de automatización de ciclo de vida del build.
*   **Docker & Docker Compose**: Necesario para levantar la base de datos de persistencia.

### Base de Datos de Persistencia (PostgreSQL)

Para interactuar con la base de datos de persistencia local levantada a través de Docker Compose, utiliza los siguientes datos de conexión:

*   **Motor**: PostgreSQL 16
*   **Host**: `localhost` (o `postgres-db` dentro de la red del contenedor)
*   **Puerto**: `5432`
*   **Base de datos**: `notification_db`
*   **Usuario**: `postgres`
*   **Contraseña**: `postgres`

#### Conexión local rápida

Si tienes instalado `psql` en tu máquina local, puedes conectarte directamente ejecutando:

```bash
psql -h localhost -U postgres -d notification_db
```

O directamente a través del contenedor de Docker en ejecución:

```bash
docker exec -it postgres-db psql -U postgres -d notification_db
```

### Broker de Mensajería (RabbitMQ)

Para interactuar y monitorear el broker de mensajería asíncrona local levantado a través de Docker Compose, utiliza los siguientes datos de conexión:

*   **Motor**: RabbitMQ (Management Alpine)
*   **Protocolo AMQP**: `amqp://localhost:5672` (o `rabbitmq` dentro de la red del contenedor)
*   **Interfaz de Administración (Management UI)**: [http://localhost:15672/](http://localhost:15672/)
*   **Usuario**: `guest`
*   **Contraseña**: `guest`

#### Topología y mensajes muertos

| Recurso | Nombre | Rol |
| --- | --- | --- |
| Exchange | `notification.exchange` | Topic, recibe los eventos publicados tras el commit |
| Cola | `notification.queue` | Cola de trabajo que consume el servicio |
| Exchange de descarte | `notification.dlx` | Directo, destino de los mensajes rechazados |
| Cola de descarte | `notification.queue.dlq` | Estacionamiento, sin consumidor |

Un mensaje que el consumidor no puede procesar nunca se descarta hacia `notification.dlx` y queda estacionado en `notification.queue.dlq` para inspección manual.

> **Al actualizar un entorno ya existente hay que arrancar con volúmenes limpios**:
> ```bash
> docker compose down -v && docker compose up --build -d
> ```
> Por dos motivos independientes, ambos derivados de que `rabbitmq_data` y `postgres_data` son volúmenes persistentes:
> *   `notification.queue` se declara con argumentos de descarte, y RabbitMQ rechaza redeclarar una cola durable con argumentos distintos (`PRECONDITION_FAILED`).
> *   La migración `V1` incorpora columnas nuevas, así que su checksum cambió y Flyway aborta si detecta que la versión aplicada no coincide con el script.
>
> Las pruebas de integración no se ven afectadas: Testcontainers levanta base y broker limpios en cada ejecución.

## 🧪 Ejecución de Pruebas

El proyecto cuenta con una estrategia de pruebas robusta dividida en dos niveles para maximizar tanto la rapidez en el desarrollo como la fiabilidad de la integración con la infraestructura.

### 1. Pruebas Unitarias
Están enfocadas en validar las reglas de negocio en el core del dominio en aislamiento absoluto: las invariantes de la entidad (`uy.com.faller.domain.model`) y la máquina de estados del despacho (`uy.com.faller.domain.service`), con dobles en memoria de los puertos de salida.
* **Características**: No cargan el contexto de Spring, no requieren Docker, ni realizan operaciones de I/O. Se ejecutan en milisegundos.
* **Comando para ejecutarlas**:
  ```bash
  mvn test
  ```

### 2. Pruebas de Integración
Validan la interacción de los adaptadores con la infraestructura real de persistencia y mensajería (PostgreSQL y RabbitMQ).
* **Características**: Utilizan **Testcontainers** para levantar instancias de contenedores reales y efímeros durante la suite de pruebas. El framework gestiona automáticamente la configuración mediante la anotación `@ServiceConnection` (Spring Boot 3.1+).
* **Precondición**: Requiere tener el **Daemon de Docker** corriendo en la máquina local o entorno de CI.
* **Comando para ejecutarlas**:
  ```bash
  mvn test -Dgroups="integration" # Si se categorizan por tags o se ejecutan por separado
  # O simplemente ejecuta toda la suite incluyendo unitarias e integración:
  mvn test
  ```
* **Uso de la Clase Base**: Para crear una nueva prueba de integración, basta con heredar de la clase base `AbstractIntegrationTest`:
  ```java
  package uy.com.faller;

  import org.junit.jupiter.api.Test;
  import uy.com.faller.config.AbstractIntegrationTest;

  class MiServicioIntegrationTest extends AbstractIntegrationTest {
      @Test
      void probarFlujoCompleto() {
          // PostgreSQL y RabbitMQ ya están listos y conectados automáticamente
      }
  }
  ```

## Credenciales de prueba

*   **API Key** (header `X-API-KEY`): `dreadnought-secret-key-2026`
    *   Se puede sobreescribir por entorno con la variable `APP_SECURITY_API_KEY`, sin recompilar ni tocar la imagen:
      ```bash
      APP_SECURITY_API_KEY=mi-clave docker compose up -d
      ```
    *   El valor por defecto existe solo para poder levantar el proyecto sin configuración previa. Está en el repositorio, así que hay que decirlo sin adornos: **no es un secreto protegido**, y en un despliegue real la clave se inyecta desde el entorno o desde un gestor de secretos.
*   Script de ejemplo: `./requests.sh` (casos 202 / 401 / 400 / GET de estado)
*   **PostgreSQL**: usuario `postgres` / contraseña `postgres` (base `notification_db`, puerto `5432`)
*   **RabbitMQ**: usuario `guest` / contraseña `guest` (AMQP `5672`, Management UI `http://localhost:15672/`)
*   Swagger UI y `/actuator/health` no exigen API Key; los endpoints de negocio sí (botón **Authorize** en Swagger).

### Contrato de errores

Toda respuesta de error usa el mismo esquema, incluidos el 401 del filtro de API Key y los errores que resuelve el framework (JSON malformado, canal inexistente, UUID inválido, ruta o método no soportados):

```json
{
  "timestamp": "2026-07-25T16:46:57.597455Z",
  "status": 400,
  "error": "Bad Request",
  "message": "La validación del payload ha fallado",
  "errors": [{ "field": "channel", "message": "El canal indicado no está soportado aún" }]
}
```

## API rápida

Aceptación asíncrona (`POST`) y consulta de estado (`GET`). Por ahora solo el canal `LOG` está habilitado en el ingreso; el consumer despacha por log estructurado JSON.

```bash
# Crear (202 + id)
curl -s -X POST "http://localhost:8080/api/v1/notifications" \
  -H "X-API-KEY: dreadnought-secret-key-2026" \
  -H "Content-Type: application/json" \
  -d '{
    "recipient": "john.doe@example.com",
    "channel": "LOG",
    "subject": "Registro Exitoso",
    "body": "Hola John",
    "priority": "HIGH"
  }'

# Consultar estado
curl -s "http://localhost:8080/api/v1/notifications/<notificationId>" \
  -H "X-API-KEY: dreadnought-secret-key-2026"
```

### Metadatos: qué es del cliente y qué es del sistema

El campo `metadata` del payload es del cliente y solo del cliente: se persiste tal cual y se devuelve tal cual en el `GET`. El rastro de auditoría del sistema (causa e instante de un fallo de despacho) vive en una columna aparte, `audit_metadata`, y **no** se expone por la API.

Están separados por dos motivos concretos. Si compartieran un único mapa, quien consume la API podría enviar las mismas claves que usa el sistema y falsificar el rastro de auditoría; y el mensaje de la excepción interna que causó el fallo viajaría de vuelta en la respuesta HTTP, filtrando detalles de infraestructura a quien no tiene por qué verlos.

## Decisiones de diseño (resumen)

*   Arquitectura hexagonal: dominio (`domain`) Java puro; casos de uso con TX/retry en `application`; adaptadores web/JPA/Rabbit en el borde.
*   Autenticación por API Key para integraciones server-to-server (sin IdP en esta fase).
*   Persistencia en PostgreSQL (esquema versionado con Flyway) + encolado en RabbitMQ tras el commit de la transacción de aceptación.
*   Despacho por estrategia/registry de canales (`LOG` implementado); TX de entrega desacoplada de la aceptación HTTP.
*   Observabilidad: logs JSON + `traceId`/`spanId` (Micrometer Tracing) y `notificationId` en logs de negocio; los destinatarios se enmascaran antes de llegar a las trazas.
*   Documentación viva OpenAPI 3 / Swagger UI.

## Trade-offs y limitaciones

Resumen ejecutivo. El detalle de alternativas descartadas y justificación está en [`CHANGELOG.md`](CHANGELOG.md), commit a commit.

*   **Async sin XA / sin Outbox**: se responde `202` tras persistir; la publicación en Rabbit reintenta en background. Si el broker cae de forma prolongada, la notificación puede quedar `FAILED` y requiere reproceso (ver trabajo a futuro).
*   **Hexágono estricto en dominio**: `domain` sin Spring; `@Transactional` / `@Retryable` / logging estructurado viven en `application`; eventos y registry de canales se publican/resuelven vía puertos de salida.
*   **Un solo canal de despacho (`LOG`)**: `EMAIL` y `SERVICE` se rechazan en validación hasta implementar sus procesadores.
*   **`priority` se persiste** pero aún no altera el orden de las colas.
*   **DLQ sin reproceso automático**: los mensajes irrecuperables quedan estacionados para inspección. No hay reintento con TTL ni parking-lot automatizado; vaciar la cola es una decisión operativa consciente.
*   **Índice parcial sin consumidor en el código**: `(status, created_at) WHERE status <> 'SENT'` existe para el triaje operativo de lo no entregado. Ninguna consulta de la aplicación lo usa hoy.
*   **Flyway + `ddl-auto=validate`**: el esquema solo evoluciona por migraciones versionadas (más disciplina, menos magia de Hibernate).
*   **API Key vs OAuth2/JWT**: se priorizó Time-to-Market y latencia en un escenario server-to-server. La clave se inyecta por entorno, pero el valor por defecto vive en el repositorio: no hay gestor de secretos en este alcance.

## Consideración sobre Jakarta EE

Si este servicio debiera desplegarse en un servidor de aplicaciones Jakarta EE (por ejemplo WildFly), el diseño hexagonal se mantiene: el núcleo (`domain` + puertos) no depende de Spring y podría reutilizarse. Cambiaría principalmente la capa de orquestación e infraestructura:

*   Sustituir Spring MVC / Security por JAX-RS + filtros/security del contenedor (o MicroProfile JWT si hubiera tokens).
*   Reemplazar Spring Data JPA y el wiring por CDI + JPA del servidor; Flyway seguiría siendo válido como migrador externo o integrado al arranque.
*   Intercambiar Spring AMQP por un cliente JMS/AMQP portable o un resource adapter del servidor; los puertos `NotificationMessageSenderPort` / consumer se reimplementarían como adaptadores.
*   Sustituir `@Transactional` / Spring Retry por JTA del contenedor e interceptores CDI (o MicroProfile Fault Tolerance) para reintentos.
*   Actuator/Micrometer se mapearían a MicroProfile Health/Metrics/OpenTelemetry según el runtime.

En resumen: se preservaría el hexágono y se reescribirían los adaptadores y el cableado; no el modelo de negocio.

## Trabajo a futuro

Funcionalidades fuera del alcance actual del servicio, a evaluar según prioridad de negocio:

*   **Canal EMAIL** (y/o SERVICE): segundo canal de despacho exigido por el enunciado, con SMTP de prueba (p. ej. Mailhog).
*   **Job de reproceso de notificaciones `FAILED`**: Scheduler que reintente publicar en RabbitMQ las notificaciones marcadas como `FAILED` por fallo de ingreso al broker (por ejemplo, tras una ventana de indisponibilidad prolongada de RabbitMQ). Es el consumidor natural del índice parcial sobre `status`.
*   **Gestor de secretos**: la API Key se inyecta por entorno, pero sigue teniendo un valor por defecto en el repositorio. Integrar Vault, AWS Secrets Manager o los secretos del orquestador es lo que la convierte en un secreto de verdad, junto con soporte para rotación y varias claves activas.
*   **Tratamiento de la cola de mensajes muertos**: alerta sobre profundidad de `notification.queue.dlq` y una herramienta de reinyección selectiva tras corregir la causa raíz, hoy resuelto con inspección manual desde la Management UI.
*   **Observabilidad operativa**: Dashboard, métricas o alertas sobre volumen de `PENDING`/`FAILED`, latencia de encolado y tasas de reintento — la forma concreta (Management UI de Rabbit, Grafana, panel propio, etc.) queda a criterio del negocio.
