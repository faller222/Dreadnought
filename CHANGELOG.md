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
