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

## Precondiciones

Para compilar, ejecutar y testear este servicio de forma local, se requieren las siguientes herramientas instaladas en el sistema operativo:

*   **Java 21**: JDK recomendado para aprovechar las características modernas del lenguaje.
*   **Maven 3.9+**: Gestor de dependencias y herramienta de automatización de ciclo de vida del build.
*   **Docker & Docker Compose**: Necesario para levantar la base de datos de persistencia.

## Credenciales de prueba

Pendientes: se documentarán al incorporar cada componente (PostgreSQL, RabbitMQ, API Key).
