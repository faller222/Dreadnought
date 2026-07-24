# Changelog

Todos los cambios notables en este proyecto serán documentados en este archivo, vinculados al commit correspondiente para mantener la trazabilidad de las decisiones de diseño y trade-offs.

---

## [Commit 1] docs: inicializar repositorio con CHALLENGE.md

*   **Descripción**: Creación inicial del repositorio del proyecto. Se añade únicamente el archivo de requerimientos `CHALLENGE.md` provisto para la prueba técnica, estableciendo las reglas del juego.
*   **Decisiones de Diseño**:
    *   Preservar el enunciado del problema original en el repositorio para contar con una fuente única de verdad de los requerimientos desde el primer minuto.

---

## [Commit 2] chore: bootstrapping de Spring Boot 3 con Java 21 y Maven

*   **Descripción**: Inicialización de la estructura del proyecto utilizando Spring Boot 3.3.2, Java 21 y Maven como herramienta de construcción. Configuración inicial del archivo `.gitignore` para omitir binarios, archivos generados por IDEs (IntelliJ, Eclipse, VSCode) y del sistema operativo. Además, se añade el archivo `README.md` inicial con la estructura de base.
*   **Decisiones de Diseño**:
    *   Se configuraron únicamente las dependencias de base necesarias para levantar un servidor web (`spring-boot-starter-web`) y ejecutar pruebas (`spring-boot-starter-test`). Se evita añadir dependencias de bases de datos o colas de mensajería para no sobrecargar el classpath de dependencias no utilizadas en esta fase inicial.

---

## [Commit 3] build: dockerizar aplicación y configurar docker-compose base

*   **Descripción**: Dockerización inicial del servicio de notificaciones y configuración de la infraestructura local base con Docker Compose. Se introduce un Dockerfile multistage optimizado y un archivo docker-compose.yml que orquesta el arranque del servicio en aislamiento.
*   **Decisiones de Diseño**:
    *   **Dockerfile Multistage**: Se divide el proceso en dos etapas para separar la compilación (entorno pesado con JDK y Maven) de la ejecución (JRE mínimo).
    *   **Optimización de Caché**: Se copia primero únicamente el archivo `pom.xml` y se ejecuta `mvn dependency:go-offline` para cachear las dependencias en una capa independiente de Docker, evitando descargas redundantes en compilaciones subsiguientes si el código fuente cambia.
    *   **Seguridad (Principio de Menor Privilegio)**: No se ejecuta el contenedor como `root`. Se crea un usuario de sistema y grupo no privilegiados (`spring`) en la imagen final Alpine para la ejecución segura del JRE.
    *   **Límites de Recursos y Ergonomía JVM**: Se definen límites de memoria (`deploy.resources.limits.memory` de 512MB) en el Compose y se pasa la flag `-XX:MaxRAMPercentage=75.0` a la JVM para asegurar que la máquina virtual de Java respete las restricciones de memoria del contenedor y no cause bloqueos del Host (OOM killer).
    *   **Contexto de build acotado (`.dockerignore`)**: Se excluyen `target/`, `.git/`, documentación y clientes de prueba del contexto que se envía al daemon de Docker. Sin esto, cada build sube artefactos compilados e historial que la imagen no necesita.
*   **Trade-off (Multistage vs Single-stage Build)**:
    *   **Alternativas evaluadas**: Single-stage Dockerfile (copiando el `.jar` ya compilado localmente con Maven) vs Multistage Dockerfile (compilando dentro del contenedor).
    *   **Decisión**: Dockerfile Multistage.
    *   **Justificación**: Aunque la compilación multistage tiene un pequeño coste en tiempo de build inicial, garantiza la reproducibilidad absoluta del artefacto en cualquier máquina limpia que solo disponga de Docker, abstrayendo por completo la versión del JDK local y previniendo el clásico "en mi máquina funciona". Además, al no depender de compilaciones locales previas, se evitan errores de sincronización entre el estado local de la máquina del desarrollador y el contenedor. El coste en tiempo se mitiga drásticamente mediante el cacheado inteligente de capas de dependencias.
    *   **Trade-off de Entorno de Ejecución (Alpine vs Debian-slim)**:
        *   Se seleccionó `eclipse-temurin:21-jre-alpine` por su tamaño extremadamente reducido (~180MB vs >300MB de Debian). El trade-off asumido es la dependencia de `musl libc` en Alpine en lugar de `glibc`. Si en el futuro se requieren integraciones con librerías que dependan de binarios nativos no compatibles con `musl`, se evaluará la migración a una imagen base de Debian-slim.

---
