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
    *   Health Check o endpoints (según se implementen): `http://localhost:8080/`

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

## Credenciales de prueba

*   **PostgreSQL**: usuario `postgres` / contraseña `postgres` (base `notification_db`, puerto `5432`)
*   **RabbitMQ**: usuario `guest` / contraseña `guest` (AMQP `5672`, Management UI `http://localhost:15672/`)
*   Pendiente: API Key (se documenta al incorporar la capa REST).
