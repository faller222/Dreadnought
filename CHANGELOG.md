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

## [Commit 4] feat: definir modelo de dominio hexagonal para Notificaciones

*   **Descripción**: Definición e implementación del modelo de negocio puro (core de dominio) para las notificaciones, estableciendo las entidades y enums fundamentales libres de dependencias tecnológicas.
*   **Decisiones de Diseño**:
    *   **Aislamiento Total del Core**: Se prohíbe explícitamente el uso de cualquier anotación de Spring, JPA, Lombok o Jackson en el paquete `uy.com.faller.domain.model` para garantizar la adherencia estricta a la Arquitectura Hexagonal y DDD. El dominio es Java 21 puro.
    *   **Protección de Invariantes**: La entidad `Notification` es auto-validable y protege activamente sus reglas de negocio al momento de la instanciación a través de un constructor robusto y validaciones explícitas de precondiciones, impidiendo la existencia de un objeto en estado inconsistente.
    *   **Inmutabilidad Defensiva**: Se diseñó `Notification` como una entidad con campos finales. La colección de metadatos (`metadata`) se expone y almacena utilizando mapas inmutables (`Map.copyOf`) para neutralizar cualquier efecto secundario o mutación de estado fuera de las fronteras de la entidad.
    *   **Identidad Fuerte**: Se seleccionó el tipo `UUID` sobre `String` para el identificador único con el objetivo de reforzar el tipado fuerte y la robustez técnica en el core del dominio.
    *   **`toString` sin datos personales**: omite destinatario y cuerpo. Un `toString` acaba en logs y en mensajes de excepción sin que nadie lo decida explícitamente; el identificador alcanza para recuperar el registro completo cuando hace falta.
*   **Trade-off (Independencia Tecnológica vs Duplicación de Código)**:
    *   **Alternativas evaluadas**: Usar el modelo de dominio directamente como entidad de persistencia (anotado con JPA/Lombok/Jackson) vs Aislar el dominio puro y utilizar patrones de mapeo (Mappers/DTOs/Persistable Entities) en los adaptadores.
    *   **Decisión**: Aislamiento estricto del dominio puro sin dependencias.
    *   **Justificación**: Aunque mapear entre modelos de dominio puro y entidades de base de datos introduce cierta redundancia y duplicación de código inicial, este desacoplamiento es indispensable en Arquitectura Hexagonal. Garantiza que las reglas y políticas de negocio queden blindadas frente a cambios de infraestructura (como migrar de SQL/JPA a un almacén NoSQL o cambiar de framework web). Además, permite ejecutar pruebas unitarias a una velocidad extraordinaria de milisegundos sin levantar ningún contexto de Spring, acelerando radicalmente el bucle de feedback del desarrollo.

---

## [Commit 5] build: inicializar Postgres en docker-compose

*   **Descripción**: Inicialización e integración del motor de persistencia relacional PostgreSQL 16 utilizando una imagen liviana basada en Alpine en el entorno de Docker Compose, preparando la infraestructura local para la futura persistencia de datos.
*   **Decisiones de Diseño**:
    *   **Persistencia Local**: Se define un volumen nombrado de Docker (`postgres_data`) para asegurar que la información persista a través de reinicios del entorno.
    *   **Arranque Secuencial**: Se configura un healthcheck nativo usando `pg_isready` en `postgres-db`. La aplicación (`notification-service`) depende de este healthcheck para iniciar de forma segura solo cuando la base de datos esté lista.
    *   **Límites de Recursos**: Se limitan los recursos de Postgres (`deploy.resources.limits.memory: 256M`) para garantizar un stack local liviano y eficiente.
*   **Trade-off (PostgreSQL Local vs Base de Datos en Memoria [H2])**:
    *   **Alternativas evaluadas**: Postgres en Docker Compose vs. H2/Embedded Database en memoria.
    *   **Decisión**: PostgreSQL 16 (Alpine) en Docker Compose.
    *   **Justificación**: Aunque una base de datos en memoria como H2 requiere configuración cero en infraestructura y acelera las pruebas rápidas de humo, introduce una brecha peligrosa respecto a producción. Utilizar PostgreSQL en Docker Compose desde el día cero garantiza paridad entre entornos de desarrollo y productivos (Dev/Prod Parity, siguiendo los principios de 12-Factor App). Esto neutraliza de raíz sorpresas habituales de última hora relacionadas con dialectos SQL incompatibles, comportamientos específicos de motores de transaccionalidad, bloqueos concurrentes o diferencias en la persistencia de tipos complejos (como JSONB o UUIDs). El coste marginal de orquestación local se anula por completo gracias al uso de imágenes ultra livianas basadas en Alpine.

---

## [Commit 6] build: inicializar RabbitMQ en docker-compose

*   **Descripción**: Incorporación del broker de mensajería RabbitMQ en el entorno de desarrollo local orquestado por Docker Compose. Se añade la configuración del servicio `rabbitmq` habilitando tanto el protocolo AMQP como la interfaz de administración web para facilitar el monitoreo de las colas de notificaciones distribuidas.
*   **Decisiones de Diseño**:
    *   **Imagen Ligera de Gestión**: Se selecciona la imagen oficial `rabbitmq:3-management-alpine`. El uso de Alpine asegura una imagen base de tamaño sumamente contenido, optimizando la descarga y el almacenamiento en disco de las dependencias locales.
    *   **Exposición de Puertos Clave**: Se publican el puerto `5672` (comunicación estándar para clientes AMQP 0-9-1) y el puerto `15672` para el panel de administración web (Management UI).
    *   **Credenciales por Defecto Explícitas**: Se definen de forma explícita las variables de entorno `RABBITMQ_DEFAULT_USER` y `RABBITMQ_DEFAULT_PASS` con valores por defecto (`guest`/`guest`) para homogeneizar y facilitar la conexión de los servicios locales sin configuraciones manuales complejas.
    *   **Healthcheck de Diagnóstico**: Se incluye un healthcheck nativo y robusto utilizando la herramienta integrada `rabbitmq-diagnostics -q ping`. El servicio `notification-service` declara `depends_on: rabbitmq` con `condition: service_healthy`, de modo que la aplicación solo arranca cuando el broker responde al diagnóstico.
    *   **Arranque Secuencial Completo**: `notification-service` espera a que tanto PostgreSQL como RabbitMQ estén healthy antes de iniciar, evitando carreras de conexión al broker en el primer boot local.
    *   **Límites de Recursos**: Fieles al principio de contención de consumo en entornos de desarrollo, se configuran límites de recursos (`limits.memory: 384M` y `reservations.memory: 256M`) garantizando que RabbitMQ no asfixie los recursos de la máquina host del desarrollador.
    *   **Persistencia de Mensajería**: Se añade un volumen nombrado `rabbitmq_data` mapeado a `/var/lib/rabbitmq` para preservar la configuración del broker, definiciones de colas, exchanges y los mensajes persistidos durante reinicios del contenedor, asegurando que un reinicio del entorno no destruya el estado del sistema de colas.
*   **Trade-off (RabbitMQ con Management UI vs RabbitMQ sin Management UI [Core])**:
    *   **Alternativas evaluadas**: RabbitMQ standard/core (`rabbitmq:3-alpine`) vs RabbitMQ con plugin de administración preinstalado (`rabbitmq:3-management-alpine`).
    *   **Decisión**: `rabbitmq:3-management-alpine`.
    *   **Justificación**: Aunque la versión core sin UI reduce ligeramente el footprint de memoria de arranque y el tamaño de la imagen final, en un entorno de desarrollo local de un sistema de notificaciones distribuidas, la Developer Experience (DX) es crítica. El plugin de administración web integrado en la variante `-management` provee un panel gráfico invaluable para visualizar la creación de exchanges, el ruteo de mensajes, el estado de las colas, las tasas de consumo en tiempo real y realizar "dead-lettering" manual o debugging visual instantáneo. Al estar basada en Alpine, el impacto extra en disco y memoria es despreciable frente al enorme salto de productividad que representa para el desarrollador a la hora de diagnosticar fallos en la capa de transporte de mensajería.


---

## [Commit 7] test: configurar Testcontainers para pruebas de integración

*   **Descripción**: Configuración e integración de la infraestructura base de Testcontainers para soportar pruebas de integración consistentes y herméticas. Se introduce la clase base abstracta `AbstractIntegrationTest` configurando los contenedores de PostgreSQL y RabbitMQ mediante `@ServiceConnection`, el test de humo `InfrastructureSmokeTest` para validación automatizada de conectividad, y el archivo `docker-java.properties` para garantizar compatibilidad con Docker Desktop moderno (Engine 29+) en macOS.
*   **Decisiones de Diseño**:
    *   **Uso de `@ServiceConnection` de Spring Boot 3.1+**: En lugar de recurrir al clásico bloque boilerplate de `@DynamicPropertySource` para mapear manualmente puertos dinámicos efímeros a variables de Spring (como `spring.datasource.url` o `spring.rabbitmq.port`), se utilizó la anotación `@ServiceConnection` en las propiedades de los contenedores. Spring Boot se encarga de descubrir los contenedores de Postgres y RabbitMQ en tiempo de ejecución y conectar automáticamente el `DataSource` y la conexión de AMQP a través de la infraestructura interna de autoconfiguración de testing del framework.
    *   **Contenedores Estáticos Compartidos**: Los contenedores de PostgreSQL y RabbitMQ se configuran como estáticos con la anotación `@Container` dentro de la clase base abstracta para que su ciclo de vida JUnit sea gestionado de manera óptima por `@Testcontainers`, compartiendo la misma instancia de contenedores a lo largo de las distintas clases de tests que extiendan de ella, reduciendo el overhead de inicialización drásticamente y evitando levantar contenedores por cada clase de prueba individual.
    *   > **Actualizado en el Commit 9**: este enfoque se reemplazó por el patrón Singleton con arranque en bloque estático. El detalle y el motivo están documentados en la entrada de ese commit.
    *   **Validación de Humo Aislada (`InfrastructureSmokeTest`)**: Creación de pruebas de humo explícitas que verifiquen únicamente el ciclo de vida básico y la disponibilidad de PostgreSQL y RabbitMQ en el contexto de Spring Boot, logrando un diagnóstico hermético e independiente de la lógica de negocio o adaptadores.
    *   **Hotfix de API de Docker (`docker-java.properties`)**: Configuración estricta de `api.version=1.44` para mitigar el error `BadRequestException (Status 400: client version 1.32 is too old)` en macOS, provocado por la desconexión entre la versión por defecto de la librería interna `docker-java` de Testcontainers 1.x (que asume API v1.32) y los motores de Docker modernos (como Docker Engine 29+ que exigen un API mínimo de 1.40 o 1.44).
*   **Trade-off (Testcontainers vs. Base de Datos en Memoria [H2] o Mocks)**:
    *   **Alternativas evaluadas**: Base de datos en memoria (H2) y mocks de colas frente a contenedores reales con Testcontainers.
    *   **Decisión**: Testcontainers con imágenes oficiales ligeras de PostgreSQL (`postgres:16-alpine`) y RabbitMQ (`rabbitmq:3-management-alpine`).
    *   **Justificación**: Las bases de datos en memoria como H2 o los mocks puros de colas introducen una falsa sensación de seguridad debido a la brecha de paridad de entornos (Dev/Test/Prod Parity). H2 tiene diferencias críticas de dialectos, tipos avanzados de datos (como JSONB) y comportamientos de concurrencia respecto a PostgreSQL. Los mocks de RabbitMQ, por su parte, ocultan bugs reales de serialización, ruteo o comportamiento transaccional de colas que solo se detectan en producción. Aunque Testcontainers introduce una ligera latencia en la primera inicialización al descargar y levantar las imágenes en Docker, garantiza que los tests de integración se ejecuten sobre las mismas tecnologías, versiones y comportamientos del motor real de producción, asegurando un nivel de fidelidad e inmunidad a fallos inigualable.
*   **Trade-off (Resolver compatibilidad Docker API vía properties vs. Forzar actualización de Testcontainers)**:
    *   **Alternativas evaluadas**: Forzar la actualización inmediata de la biblioteca Testcontainers a la versión 2.x (que negocia la API automáticamente) vs Pinning manual mediante un archivo de propiedades de classpath.
    *   **Decisión**: Pinning manual a través de `docker-java.properties`.
    *   **Justificación**: Aunque migrar a Testcontainers 2.x soluciona el problema de raíz, las integraciones internas de Spring Boot 3.3.2 en su ecosistema de `spring-boot-testcontainers` heredan y están optimizadas para la versión gestionada en el parent pom (versiones 1.19.x/1.21.x). Forzar una actualización de versión mayor (v2.x) de forma prematura podría generar conflictos colaterales con las dependencias de autoconfiguración del starter. Un archivo de configuración liviano como `docker-java.properties` en el classpath de testing resuelve el problema inmediatamente sin romper la suite de pruebas ni comprometer el classpath gestionado por Spring Boot, garantizando la Developer Experience (DX) local de manera robusta y estable.

---

## [Commit 8] feat: capa REST (Controller, DTOs), validación de errores y seguridad API Key

*   **Descripción**: Implementación completa del adaptador de entrada REST, la validación sintáctica de los payloads mediante Jakarta Validation, el manejo global de errores estructurado y la protección de los endpoints mediante un mecanismo de autenticación por API Key (X-API-KEY). Se añaden además pruebas de integración completas utilizando Testcontainers para asegurar el funcionamiento hermético de la validación y seguridad. **Nacen** los clientes de prueba locales: `requests.sh` (cURL) y `requests.http` (IntelliJ HTTP Client), con casos LOG / 401 / canal no soportado / validación.
*   **Decisiones de Diseño**:
    *   **Ubicación de los Adaptadores y DTOs**: Se ubica el controlador `NotificationController` y su DTO `NotificationRequest` estrictamente bajo el paquete `adapters.in.web`, asegurando que la infraestructura de transporte web esté aislada. El framework Spring Boot y su tecnología HTTP se tratan como un mero detalle de implementación, protegiendo al dominio de fugas tecnológicas.
    *   **Mecanismo de Excepciones Centralizado**: El uso de `@RestControllerAdvice` e interceptores de Spring en `config.exception` permite transformar errores del framework en un formato estandarizado (`ErrorResponse`), desacoplando a los clientes de las trazas de error del servidor.
    *   **Un único contrato de error, sin agujeros**: El handler hereda de `ResponseEntityExceptionHandler` para cubrir también lo que resuelve el propio framework (JSON malformado, enum inexistente, ruta inexistente, método no permitido) y suma una red de contención para lo inesperado. El 401 del filtro de API Key emite el mismo `ErrorResponse` que el resto de la API en lugar de un JSON propio. Además, el despacho interno hacia `/error` se declara `permitAll()`: la cadena de Spring Security también se aplica al `DispatcherType.ERROR` y, con el contexto de seguridad ya limpiado, cualquier error terminaría respondiendo 403 sin cuerpo en vez del código real.
    *   **Límites de longitud alineados con el esquema**: `@Size(max = 255)` en `recipient` y `subject` para que el límite de la columna se valide en el borde y devuelva 400, en lugar de estallar como violación de integridad contra la base de datos.
    *   **Filtro fuera del registro automático**: `ApiKeyAuthFilter` no se anota como `@Component`; se instancia desde `SecurityConfig`. Spring Boot registra automáticamente cualquier `Filter` expuesto como bean en la cadena del servlet, lo que lo ejecutaría por duplicado fuera del control de la configuración de seguridad. La comparación de la clave usa `MessageDigest.isEqual` para no filtrar información por temporización.
    *   **Fail-fast de canales soportados**: Anotación `@SupportedChannel` en el DTO que permite únicamente `LOG` (único canal con procesador implementado). `EMAIL`/`SERVICE` se rechazan con estado HTTP 400 antes de aceptar la solicitud, evitando persistir `PENDING` de canales sin despacho.
    *   **Clientes de prueba (`requests.sh` + `requests.http`)**: DX local desde el día del adaptador REST; `requests.http` cubre los mismos escenarios base que el script cURL para el HTTP Client de IntelliJ.
    *   **Credenciales de prueba en README**: Se documenta la API Key (`X-API-KEY`) y se apunta a `requests.sh` / `requests.http` para ejercitar el adaptador REST sin placeholders.
    *   **Clave inyectada por entorno (`APP_SECURITY_API_KEY`)**: `app.security.api-key=${APP_SECURITY_API_KEY:...}` y la variable declarada en Compose. Conviene ser preciso sobre qué resuelve esto y qué no: el valor por defecto sigue estando en el repositorio, así que **no** es un mecanismo de protección del secreto. Lo que habilita es rotar la clave por entorno sin recompilar ni tocar el artefacto, que es el requisito real de operación. La alternativa de no definir un valor por defecto y fallar al arrancar se descartó porque obliga a configurar variables antes de poder levantar el proyecto por primera vez, y ese peaje de arranque no se paga solo. Un secreto de verdad se resuelve con un gestor de secretos, y eso queda documentado como trabajo futuro en lugar de simularse acá.
    *   **Sin datos personales en los logs (`PiiMasker`)**: el log de aceptación registra el destinatario enmascarado (`d***@example.com`). Un log se replica, se agrega en un indexador y se retiene por meses: guardar la dirección completa multiplica la superficie de exposición sin aportar nada, porque el `notificationId` ya permite recuperar el dato real desde la base cuando una investigación lo justifica. La utilidad es estática y pura, sin Spring, y vive en `adapters.logging` porque es una decisión de presentación de los adaptadores y no una regla de dominio.
*   **Trade-off de Seguridad (API Key vs OAuth2/JWT)**:
    *   **Alternativas evaluadas**: Mecanismo de autenticación centralizado (OAuth2 con Client Credentials / JWT firmado) vs Validación nativa por API Key mediante filtros de Spring Security.
    *   **Decisión**: Validación por API Key nativa mediante el header `X-API-KEY` y un filtro personalizado `ApiKeyAuthFilter`.
    *   **Justificación**: Tratándose de una integración típicamente Server-to-Server en un servicio de notificaciones asíncronas y distribuidas, la introducción de un servidor de identidad (IdP) o la sobrecarga de validar firmas criptográficas complejas (JWT) aumentaría significativamente la complejidad del ecosistema y el Time-to-Market de la fase inicial. La API Key ofrece un control de acceso fuerte, directo y de bajísima latencia que satisface plenamente las necesidades de comunicación segura entre microservicios internos del backend, posponiendo esquemas más pesados para cuando existan requerimientos de control de acceso granular (RBAC) o clientes externos directos.
*   **Trade-off Arquitectónico (Ubicación de Seguridad bajo config vs adapters)**:
    *   **Alternativas evaluadas**: Colocar clases de seguridad (como filtros y configuraciones) bajo `adapters.in.web.security` frente a colocarlas bajo `config.security`.
    *   **Decisión**: Ubicar la seguridad bajo el paquete transversal `config.security`.
    *   **Justificación**: La seguridad en Spring Security es un aspecto transversal ("cross-cutting concern") que intercepta el ciclo de vida de la petición HTTP antes de llegar a los controladores de la aplicación. No pertenece a la semántica del adaptador de entrada web per se, sino a la infraestructura de red, cableado y configuración del ecosistema de Spring. Mantenerlo en `config` previene que contaminemos el paquete de adaptadores (que debería contener pura lógica de traducción HTTP/REST a puertos de entrada) con detalles del ciclo de vida e interceptores del contenedor del framework.

---

## [Commit 9] feat: caso de uso, persistencia (Postgres), publicación en RabbitMQ y resiliencia

*   **Descripción**: Implementación del núcleo de negocio y adaptadores de salida para persistencia en PostgreSQL y encolado en RabbitMQ. El caso de uso persiste la notificación, responde HTTP 202 con `notificationId` y estado tras el commit, y publica el evento de forma asíncrona con reintentos configurables. Se expone además `GET /api/v1/notifications/{id}` para consultar el estado. Se extienden `requests.sh` y `requests.http` (nacidos en Commit 8) con consulta GET (CASO 1b / request GET). Si el broker no es alcanzable tras agotar los reintentos, la notificación queda registrada como `FAILED` con trazas en metadata.
*   **Decisiones de Diseño**:
    *   **Respuesta 202 con identificador**: el POST devuelve `NotificationResponse` (`id`, `status`, …) para que el cliente pueda correlacionar y consultar el ciclo de vida sin inspeccionar logs ni la base.
    *   **Consulta de estado (`GetNotificationUseCase`)**: lectura por id sobre el puerto de repositorio; 404 si no existe.
    *   **Dominio puro + capa `application`**: `NotificationService` (domain) solo usa puertos (`NotificationRepositoryPort`, `DomainEventPublisherPort`). TX y cableado Spring viven en `NotificationApplicationService`; `ApplicationEventPublisher` queda encapsulado en un adaptador.
    *   **Metadatos del cliente separados del rastro de auditoría**: al aparecer el primer estado terminal aparece también la necesidad de registrar por qué falló, y ese dato no es del cliente. `Notification` gana un segundo mapa, `auditMetadata`. Con un único mapa, quien consume la API podría enviar las mismas claves que usa el sistema y falsificar el rastro, y ese rastro viajaría de vuelta en la respuesta HTTP filtrando mensajes de excepción internos. Son dos datos con dueño, ciclo de vida y visibilidad distintos, así que son dos campos y dos columnas.
    *   **Transiciones como métodos del modelo (`withStatus`, `withFailure`)**: derivar un nuevo estado es responsabilidad de la entidad, no de quien la usa. `withFailure` recibe el `Instant` por parámetro en lugar de leer el reloj, para que el modelo siga siendo determinista y testeable sin infraestructura. La alternativa era que cada sitio que necesitara una transición repitiera los nueve argumentos del constructor, con la copia del rastro de auditoría a mano y la posibilidad de olvidarse un campo.
    *   **Persistencia JSONB (`@JdbcTypeCode(SqlTypes.JSON)`)**: Los metadatos se almacenan en columnas `jsonb` nativas de PostgreSQL, evitando tablas secundarias. Son dos columnas y no una: `metadata` para lo que envía el cliente y `audit_metadata` para el rastro que escribe el sistema (`error_reason`, `failed_at`). La separación decidida en el modelo llega hasta el esquema, de modo que ni el cliente puede falsificar el rastro ni el rastro se filtra en la respuesta de la API.
    *   **Marcas de tiempo de auditoría (`created_at`, `updated_at`)**: `@CreationTimestamp` y `@UpdateTimestamp` gestionadas por Hibernate. `created_at` se declara `updatable = false` por una razón concreta y no por prolijidad: `NotificationEntity.fromDomain` construye siempre una instancia nueva y desacoplada con el `id` ya asignado, así que Spring Data resuelve cada escritura como un `merge`. Si la columna fuese actualizable, ese `merge` propagaría el `null` en memoria sobre el valor real ya persistido y la fila perdería su fecha de alta en la primera transición de estado.
    *   **Estados del ciclo de vida (`PENDING`, `SENT`, `FAILED`)**: `PENDING` al aceptar la solicitud; `FAILED` si no se logra publicar en Rabbit tras los reintentos; `SENT` queda reservado para el consumer que despache al canal final (LOG/EMAIL/SERVICE).
    *   **Publicación post-commit (`TransactionPhase.AFTER_COMMIT`)**: `PublishNotificationApplicationService` publica el evento solo tras commit exitoso de la transacción de persistencia, evitando mensajes fantasma si la base de datos hace rollback.
    *   **El orquestador de publicación vive en `application`, no en `adapters`**: la clase no importa un solo tipo de AMQP; depende de `NotificationMessageSenderPort` y de anotaciones de Spring (`@Async`, `@TransactionalEventListener`, `@Retryable`). Es la misma forma que `DispatchNotificationApplicationService` del lado consumidor, así que vive en el mismo sitio y se llama de forma simétrica. Nombrarla `RabbitMQEventDispatcher` afirmaba una dependencia con el broker que el código no tiene, y ubicarla en `adapters.out.messaging` sugería que sustituir RabbitMQ obligaría a reescribirla, cuando lo único que cambia es el adaptador que implementa el puerto.
    *   **Publicación asíncrona (`@Async`)**: El listener delega los reintentos a `notificationEventExecutor`. El cliente recibe 202 en cuanto confirma el commit; los retries de Rabbit corren en background.
    *   **Resiliencia con Spring Retry y `@Recover`**: Reintentos configurables vía `app.messaging.retry.max-attempts` y `app.messaging.retry.backoff-ms`. Tras agotarlos, `@Recover` abre `REQUIRES_NEW`, marca `FAILED` e inyecta metadata de error, sin revertir el 202.
    *   **Puerto `NotificationMessageSenderPort`**: Abstracción hexagonal para el envío AMQP (`RabbitAmqpNotificationSender`). Camino de publicación: `DomainEventPublisherPort` → `SpringDomainEventPublisherAdapter` → `PublishNotificationApplicationService` → `RabbitAmqpNotificationSender`. Permite tests de integración con `@MockBean` sobre la interfaz (Mockito en Java 21 no mockea clases concretas del adaptador).
    *   **Configuración Declarativa AMQP**: Colas, exchange (Topic) y bindings en `RabbitMQConfig`.
    *   **Topología de mensajes muertos desde el primer día**: `notification.queue` se declara encadenada a `notification.dlx`, que enruta a `notification.queue.dlq`. La cola de muertos es deliberadamente un estacionamiento sin consumidor: nadie la drena automáticamente, para que un mensaje irrecuperable quede disponible para inspección en lugar de reingresar a un ciclo de reintentos que ya se sabe que va a fallar. La otra mitad del mecanismo (`default-requeue-rejected=false`) llega en el Commit 11, junto con el consumidor que la hace necesaria.
    *   **Contenedores de test a patrón Singleton**: Se abandonan `@Testcontainers` / `@Container` (introducidos en el Commit 7) en favor de contenedores estáticos arrancados en bloque estático. Con la gestión por anotaciones, JUnit detiene y reinicia los contenedores entre clases de prueba y los puertos dinámicos cambian, mientras Spring reutiliza el contexto cacheado apuntando a los puertos viejos: el pool de HikariCP falla al reconectar. El bloque estático los arranca una sola vez por JVM. La entrada del Commit 7 queda anotada con esta corrección.
    *   **Consultas del repositorio acotadas al uso real**: `NotificationJpaRepository` expone solo lo que consume producción. Las pruebas se apoyan en el `id` que devuelve el 202, no en búsquedas por destinatario que no tendrían usuario fuera del test y que romperían ante dos notificaciones al mismo destinatario.
    *   **Configuración de retry por entorno**:
        *   Docker (`application-docker.properties`): 6 intentos × 12 s ≈ 1 minuto de backoff acumulado.
        *   Local sin perfil docker: 3 intentos × 2 s.
        *   Tests: backoff 50 ms para CI rápida.
*   **Trade-off (Pureza Hexagonal vs Pragmatismo Spring)**:
    *   **Alternativas evaluadas**: Anotar el dominio con `@Transactional`/eventos Spring vs separar una capa `application` que absorba el framework.
    *   **Decisión**: Dominio Java puro; Spring (TX, eventos vía adaptador) en `application` + `adapters`.
*   **Trade-off (Coordinación DB + Rabbit sin XA)**:
    *   **Alternativas evaluadas**: Publicación síncrona en la misma llamada de negocio vs evento interno `AFTER_COMMIT` con retry asíncrono y estado `FAILED` explícito.
    *   **Decisión**: Persistir y responder 202 tras commit; encolar en Rabbit en background con reintentos acotados. Los fallos de ingreso al broker quedan auditables en base de datos en lugar de bloquear la API ni revertir la transacción de aceptación.
    *   **Justificación**: Equilibrio entre resiliencia operativa, simplicidad de implementación y cumplimiento del requisito de procesamiento asíncrono del challenge. Evoluciones posibles (Outbox, job de reproceso, observabilidad) se documentan en el README como trabajo futuro.
*   **Tests de integración de resiliencia**:
    *   `PublishNotificationApplicationServiceFailedIntegrationTest`: 2 intentos → `FAILED`, con la causa en `audit_metadata` y la metadata del cliente intacta; 202 inmediato.
    *   `PublishNotificationApplicationServiceRetrySuccessIntegrationTest`: 2 fallos simulados + 3er envío OK; permanece `PENDING`.

---

## [Commit 10] feat: logs estructurados JSON y observabilidad con Micrometer Tracing

*   **Descripción**: Configuración de logs estructurados en JSON mediante `LogstashEncoder` y observabilidad distribuida con Micrometer Tracing (Brave). El `traceId` y `spanId` se propagan al MDC en peticiones HTTP, hilos `@Async` y mensajes AMQP; el `notificationId` se inyecta explícitamente con `StructuredArguments.kv` en la capa `application` y en los adaptadores de mensajería (el dominio permanece libre de Logstash).
*   **Decisiones de Diseño**:
    *   **`spring-boot-starter-actuator` + `micrometer-tracing-bridge-brave`**: Activa la auto-configuración de Spring Boot que registra `Slf4JEventListener` y escribe `traceId`/`spanId` en el MDC. Sin actuator, la dependencia Brave sola no pobla el MDC.
    *   **`LogstashEncoder` + `StructuredArguments.kv`**: Emisión JSON en consola con campos indexables. `kv("notificationId", ...)` se aplica en `NotificationApplicationService` y en `PublishNotificationApplicationService`, no en `domain.service`. El log de aceptación del controlador pasa también a campos estructurados: nació con interpolación `{}` porque en el Commit 8 todavía no existía la dependencia de Logstash, y quedaba como la única traza de negocio que un indexador no podía filtrar por canal.
    *   **`ContextSnapshotFactory` en `notificationEventExecutor`**: El pool `@Async` manual no hereda contexto de traza; el `TaskDecorator` propaga el MDC al hilo `notification-event-*`.
    *   **Observation en RabbitMQ**: `spring.rabbitmq.template/listener.simple.observation-enabled=true` y `ContainerCustomizer` preparan la propagación B3/W3C en publicación y consumo.
    *   **Sonda de salud accesible sin credenciales**: `/actuator/health` se excluye del filtro de API Key y se declara `permitAll()`. Un endpoint de salud detrás de autenticación no lo puede consultar ningún orquestador: ni un probe de liveness/readiness de Kubernetes, ni un health check de balanceador, ni Docker Compose. No expone detalles (`show-details` queda en su valor por defecto).
    *   **Healthcheck del propio servicio en Compose**: `notification-service` pasa a declarar su `healthcheck` contra `/actuator/health`. Hasta ahora exigía `condition: service_healthy` a Postgres y RabbitMQ pero nadie verificaba que la aplicación hubiera arrancado; `docker compose ps` ahora lo refleja.
*   **Trade-off (Trazas técnicas vs. ID de negocio)**:
    *   **Alternativas evaluadas**: Solo `traceId` de Micrometer vs. inyectar `notificationId` en cada log de negocio.
    *   **Decisión**: Combinar ambos. Micrometer gestiona la traza técnica; `kv("notificationId", ...)` permite búsqueda directa por entidad aunque el span cambie en el consumer.
    *   **Justificación**: Soporte y auditoría buscan por ID de notificación, no por traceId. Duplicar el identificador en JSON cuesta una línea por log y elimina ambigüedad en dashboards.

---

## [Commit 11] feat: consumidor RabbitMQ, despacho por canal LOG y TX3 independiente

*   **Descripción**: Implementación del adaptador de entrada AMQP (`RabbitMQNotificationListener`) y del despacho por canal `LOG`. El consumer escucha `notification.queue`; el dominio puro entrega por canal y marca estados; la capa `application` aplica reintentos y TX `REQUIRES_NEW`. Tras entrega exitosa marca `SENT`; tras agotar reintentos marca `FAILED`, sin revertir la aceptación HTTP ni la publicación en Rabbit.
*   **Decisiones de Diseño**:
    *   **Wiring simétrico Create/Dispatch**: dominio puro (`DispatchNotificationService`) + aplicación (`DispatchNotificationApplicationService`) con `@Retryable`/`@Transactional`/`ObjectProvider`. El dominio no conoce Spring.
    *   **Strategy + Registry por canal**: puerto `ChannelProcessorResolverPort`; `ChannelProcessorRegistry` lo implementa en `adapters.out.channels`, junto a los procesadores que indexa. Implementa un puerto de salida, así que es un adaptador y no configuración. Escalable a `EMAIL`/`SERVICE` sin tocar el listener ni el caso de uso.
    *   **Una sola definición de la transición a FAILED**: al nacer `DispatchNotificationService.markAsFailed`, `PublishNotificationApplicationService` pasa a delegar en el dominio en lugar de reconstruir la entidad y el rastro de error por su cuenta. Las reglas de transición de estado no se deciden en la orquestación, y mantener dos copias garantizaba que la próxima regla se aplicara en una sola de las dos rutas.
    *   **Cierre del reintento infinito (`default-requeue-rejected=false`)**: es la mitad que completa la topología de mensajes muertos declarada en el Commit 9, y llega acá porque hasta que no existe un consumidor no hay nada que pueda rechazar un mensaje. El riesgo era concreto: hay dos caminos que fallan **antes** de que intervenga el `@Retryable` del despacho, el parseo del identificador en el propio listener y la búsqueda de una notificación que no existe en la base. Ninguna de esas excepciones es de las que Spring AMQP considera fatales, así que con el valor por defecto del framework el broker devolvía el mensaje a la cola de inmediato y sin espera entre intentos: un bucle caliente, indefinido, consumiendo CPU sin avanzar nunca. El segundo escenario no es hipotético, porque `rabbitmq_data` y `postgres_data` son volúmenes independientes y borrar uno sin el otro deja mensajes apuntando a filas inexistentes. La propiedad se repite en `src/test/resources/application.properties` porque ese archivo sombrea por completo al de `src/main` en el classpath de pruebas.
    *   **`PoisonMessageDeadLetterIntegrationTest`**: publica un payload que no es un UUID y verifica que aparece en `notification.queue.dlq`, comprobando además el encabezado `x-death` que escribe el broker para confirmar que llegó por descarte desde la cola principal y no por una publicación directa. Declarar la topología no prueba nada; lo que prueba que el bucle está cortado es ver el mensaje estacionado.
    *   **Sin datos personales en la entrega por LOG**: el destinatario se enmascara con `PiiMasker` (nacido en el Commit 8). El canal `LOG` entrega escribiendo un log, así que es el sitio donde la tentación de volcar todo en texto plano es mayor; el criterio de no dejar datos personales en las trazas no admite excepciones por conveniencia del canal.
    *   **Aserción estable frente a consumidores en competencia**: con el consumidor ya en juego, los contextos de prueba cacheados comparten la cola de RabbitMQ y cualquiera puede tomar un mensaje publicado por otro. El IT de reintento exitoso pasa a afirmar que la notificación **no** quedó en `FAILED`, que es lo que le compete al despachador, en vez de fijar `PENDING` y depender de qué contexto gane la carrera.
    *   **Pruebas unitarias de la máquina de estados**: `DispatchNotificationServiceTest` cubre idempotencia de `markAsSent`, rechazo de transiciones desde estado terminal, no degradación de un `SENT` a `FAILED` y que el rastro de auditoría se escriba sin tocar la metadata del cliente. Sin Spring y sin Docker: los puertos se sustituyen por dobles en memoria y la clase corre en milisegundos. Es el retorno concreto del aislamiento del dominio decidido en el Commit 4.
    *   **TX 3 desacoplada**: Lectura sin TX larga → `processor.dispatch()` fuera de transacción → `markAsSent`/`@Recover` en `REQUIRES_NEW`. El I/O del canal no bloquea ni contamina la transacción de persistencia.
    *   **`LogChannelProcessor`**: Entrega vía log JSON de negocio (subject, body, destinatario enmascarado), distinto de los logs de lifecycle/observabilidad.
    *   **Retry de despacho**: `app.dispatch.retry.*` independiente de `app.messaging.retry.*` (TX2 vs TX3).
*   **Trade-off (Factory estática vs. inyección Spring)**:
    *   **Alternativas evaluadas**: `switch(channel)` en el servicio vs. registry con lista de beans inyectada.
    *   **Decisión**: Registry con `List<NotificationChannelProcessorPort>`, cableado desde configuración; el caso de uso de despacho no se auto-registra como estereotipo Spring.
    *   **Justificación**: Open/Closed: agregar un canal es crear un `@Component` processor, no modificar orquestación. Misma disciplina de wiring que Create.

---

## [Commit 12] feat: documentación viva OpenAPI 3 / Swagger UI

*   **Descripción**: Integración de `springdoc-openapi-starter-webmvc-ui` para exponer la especificación OpenAPI 3 en `/v3/api-docs` y la interfaz Swagger UI en `/swagger-ui/index.html`. Metadatos básicos (título, descripción, versión) externalizados en `application.properties` y cargados vía `OpenApiConfig`.
*   **Decisiones de Diseño**:
    *   **Acceso público a documentación**: Rutas de Swagger y OpenAPI excluidas del filtro `ApiKeyAuthFilter` y declaradas con `permitAll()` en `SecurityConfig`, de modo que la documentación sea consultable sin `X-API-KEY` mientras los endpoints de negocio siguen protegidos. La spec declara el esquema `ApiKeyAuth` (header `X-API-KEY`) para que Swagger UI muestre el botón **Authorize** al probar endpoints.
    *   **Versión alineada con Spring Boot 3.3.x**: `springdoc-openapi` 2.6.x según la matriz de compatibilidad oficial (2.x para Boot 3, no 3.x que apunta a Boot 4).
    *   **Idioma unificado**: título y descripción de la spec en español (`API del Servicio de Notificaciones`).

---

## [Commit 13] feat: incorporar Flyway y desactivar DDL automático de Hibernate

*   **Descripción**: Integración de Flyway (`flyway-core`, `flyway-database-postgresql`) para gestionar la evolución del esquema de base de datos mediante scripts versionados en `src/main/resources/db/migration`. Se cambia `spring.jpa.hibernate.ddl-auto` de `update` a `validate`, de modo que Hibernate solo verifique que el esquema en PostgreSQL coincide con las entidades JPA y no lo modifique en runtime. Migración inicial `V1__create_notifications_table.sql` que crea la tabla `notifications` con las columnas `metadata` y `audit_metadata` de tipo `JSONB`, las marcas `created_at` / `updated_at` y un índice parcial para el triaje operativo. Se cierra el README de entrega (health, Swagger, trade-offs resumidos, consideración Jakarta EE) apuntando al CHANGELOG para el detalle.
*   **Decisiones de Diseño**:
    *   **Evolución controlada del esquema**: Las migraciones SQL son la fuente de verdad del esquema; cualquier cambio futuro requiere un nuevo script versionado (`V2__...`, etc.) revisable en PR.
    *   **Paridad Dev/Test/Prod**: Flyway ejecuta las mismas migraciones al arrancar la aplicación (local, Docker y Testcontainers), eliminando divergencias silenciosas que `ddl-auto=update` podía introducir entre entornos.
    *   **Ruta estándar**: `spring.flyway.locations=classpath:db/migration` (convención por defecto de Flyway, declarada explícitamente para claridad operativa).
    *   **Índice parcial en lugar de índice por `status`**: `(status, created_at) WHERE status <> 'SENT'`. Un índice total sobre `status` sería prácticamente inservible: la enorme mayoría de las filas termina en `SENT`, así que el planificador preferiría recorrer la tabla antes que usarlo. El índice parcial cubre la única consulta que importa operativamente, la de lo que no se entregó y hace cuánto, y ocupa una fracción mínima. Vale ser honesto sobre su alcance: ningún código de la aplicación lo usa hoy: se justifica como herramienta de operación y diagnóstico, y por eso queda comentado en la migración en lugar de arrastrar un endpoint o un método de repositorio que nadie pidió solo para darle un consumidor artificial.
    *   **El detalle del `merge` verificado, no asumido**: `LogChannelDispatchIntegrationTest` afirma que tras pasar a `SENT` la fila conserva su `created_at` y que `updated_at` es posterior. Es la prueba de que la escritura por `merge` no pisó la marca de alta; sin ella, la configuración de las anotaciones sería una hipótesis.
*   **Trade-off (Flyway vs Hibernate ddl-auto)**:
    *   **Alternativas evaluadas**: Mantener `ddl-auto=update` vs. Flyway + `validate`.
    *   **Decisión**: Flyway con `ddl-auto=validate`.
    *   **Justificación**: `update` es conveniente al inicio pero opaco en producción: no deja historial auditable, puede aplicar cambios destructivos o inesperados, y rompe paridad con entornos donde DDL automático está prohibido. Flyway exige un paso explícito por cambio de esquema, alineado con despliegues serios y revisiones de código.

---

## [Commit 14] docs: incorporar consideración sobre Jakarta EE en el README

*   **Descripción**: Se completa la sección obligatoria del README sobre el despliegue en un servidor de aplicaciones Jakarta EE (por ejemplo WildFly), razonando qué piezas del diseño se conservan y cuáles se reescriben al cambiar de contenedor.
*   **Decisiones de Diseño**:
    *   **El hexágono es la respuesta**: al no depender `domain` ni `ports` de Spring, la respuesta al ejercicio es concreta y verificable en el propio código: se preservan núcleo y puertos, y se reimplementan adaptadores y cableado (JAX-RS, CDI, JTA, MicroProfile).
    *   **Alcance acotado a documentación**: el commit no altera código de producción, por eso se tipa como `docs:`.

---

## [Commit 15] build: agregar Mailhog al entorno de desarrollo y dependencias SMTP

*   **Descripción**: Integración de Mailhog como servidor SMTP de pruebas local (mock) y del starter `spring-boot-starter-mail`, para aislar el desarrollo del canal email y evitar el envío de correos reales durante las pruebas. Se expone SMTP (`1025`) y la UI web (`8025`) en Docker Compose, con autenticación y TLS desactivados en el perfil local/docker.
*   **Decisiones de Diseño**:
    *   **Mock SMTP local**: Mailhog captura y visualiza los mensajes sin reenviarlos a Internet, desacoplando el desarrollo de proveedores SMTP reales.
    *   **Configuración por entorno**: `localhost` fuera de Docker; hostname `mailhog` en la red interna de Compose (`application-docker.properties`).
    *   **Compatibilidad Apple Silicon**: se fija `platform: linux/amd64` porque la imagen oficial de Mailhog solo publica amd64; en Mac ARM corre vía emulación.

---

## [Commit 16] feat: canal EMAIL vía SMTP e IT con Mailhog

*   **Descripción**: Implementación del adaptador de salida `EmailChannelProcessor` (Strategy) usando `JavaMailSender` + `SimpleMailMessage` para despachar el canal `EMAIL` por SMTP (Mailhog en local). Se habilita `EMAIL` en la lista blanca de `@SupportedChannel`. Se actualizan `requests.sh` y `requests.http` (nacidos en Commit 8; GET en Commit 9) con el caso de éxito `EMAIL` y el fail-fast de canal no soportado pasa a `SERVICE`. Se agrega `EmailChannelDispatchIntegrationTest` (espejo de `LogChannelDispatchIntegrationTest`): POST `EMAIL` → consumer → SMTP → estado `SENT`. Mailhog se levanta como `GenericContainer` en `AbstractIntegrationTest` (SMTP `1025` y API HTTP `8025`, `platform: linux/amd64`) y se cablea con `@DynamicPropertySource`. `notification-service` declara `depends_on: mailhog` en Docker Compose. README: tuteo unificado, comando de tests honesto (`mvn test` sin `-Dgroups` fantasma) y nota de arranque con Mailhog.
*   **Decisiones de Diseño**:
    *   **`EmailChannelProcessor` + Open/Closed**: Nuevo `@Component` que implementa `NotificationChannelProcessorPort` y declara `supportedChannel() = EMAIL`. El registry lo descubre automáticamente; no se toca el consumer ni el caso de uso de despacho. Las excepciones de SMTP se propagan para que la resiliencia de TX3 (`@Retryable` / `@Recover`) las gestione.
    *   **`SimpleMailMessage`**: Suficiente para el challenge (texto plano: `recipient`, `subject`, `body`). MIME/HTML queda fuera de alcance. La dirección real se usa para enviar, pero la traza de confirmación registra el destinatario enmascarado con `PiiMasker`.
    *   **DX local**: extensión de `requests.sh` / `requests.http` (no nacen aquí) con POST EMAIL de éxito.
    *   **Mailhog en la base de IT**: mismo ciclo de vida singleton que Postgres/Rabbit para no romper el contexto cacheado de Spring. Se expone además su puerto HTTP (`8025`) para poder consultar su API desde las pruebas.
    *   **Verificación de entrega real, no solo de estado**: el IT afirma contra la API de Mailhog que el correo llegó con su destinatario, asunto y remitente. Que la notificación quede en `SENT` solo prueba que el envío no lanzó excepción; no prueba que el mensaje exista del otro lado.
    *   **Sin módulo Testcontainers SMTP dedicado**: `GenericContainer` + properties dinámicas; suficiente y alineado al Mailhog de Compose.

---

## [Commit 17] feat: canal SERVICE vía HTTP POST (webhook) e IT

*   **Descripción**: Implementación del adaptador de salida `ServiceChannelProcessor` (Strategy) usando `RestClient` (Spring Boot 3) para despachar el canal `SERVICE` con un HTTP POST. Se habilita `SERVICE` en la lista blanca de `@SupportedChannel`. Se agregan casos de éxito en `requests.sh` / `requests.http` (httpbin y webhook-tester local). Se agrega `ServiceChannelDispatchIntegrationTest` (espejo de `EmailChannelDispatchIntegrationTest`): POST `SERVICE` → consumer → webhook embebido → estado `SENT`, con aserción del body recibido. En Docker Compose se incorpora `ghcr.io/tarampampam/webhook-tester:2` como balde visual de webhooks (UI en `:8089`, `AUTO_CREATE_SESSIONS=true`).
*   **Decisiones de Diseño**:
    *   **`ServiceChannelProcessor` + Open/Closed**: Nuevo `@Component` que implementa `NotificationChannelProcessorPort` y declara `supportedChannel() = SERVICE`. El registry lo descubre automáticamente; no se toca el consumer ni el caso de uso de despacho. `RestClient.retrieve()` propaga 4xx/5xx y fallos de red/timeout para que TX3 (`@Retryable` / `@Recover` → `withFailure` en `audit_metadata`) actúe sin lógica extra en el adaptador.
    *   **Trade-off: `recipient` como URL del webhook**: la alternativa era meter la URL en `metadata` (`metadata.url`, `metadata.webhook`, etc.). Se descartó porque ensucia la columna del cliente con un parámetro de ruteo del sistema, rompe la simetría con LOG/EMAIL (donde `recipient` ya es “a quién va”) y obliga a validar/extraer claves mágicas fuera del modelo. Tratar la URL como destinatario mantiene el polimorfismo de `Notification` limpio y semántico: el destinatario del mensaje *es* el endpoint HTTP. `metadata` sigue siendo solo payload de negocio del cliente; los errores siguen yendo a `audit_metadata`.
    *   **Timeouts explícitos** (`app.service.connect-timeout-ms` / `read-timeout-ms`): un webhook colgado no puede retener el worker de despacho indefinidamente.
    *   **webhook-tester en Compose**: imagen existente con UI React; no se inventa un microservicio receptor. Desde el host: `http://localhost:8089/<uuid>`; desde el contenedor de la app: `http://webhook-tester:8080/<uuid>`.
    *   **IT con `HttpServer` JDK**: el balde de Compose es para DX humana; la prueba afirma entrega real contra un receptor embebido en el JVM de test, sin dependencia extra y sin acoplar la suite a la API interna de webhook-tester.

---

## [Commit 18] feat: prioridad AMQP con x-max-priority y docs de consolas

*   **Descripción**: `notification.queue` declara `x-max-priority=10`. Al publicar, `RabbitAmqpNotificationSender` mapea el enum de dominio (`LOW→1`, `MEDIUM→5`, `HIGH→9`) a `MessageProperties.priority`. El evento `NotificationSavedEvent` y el puerto de envío transportan la prioridad para no releer la fila. El consumer no cambia: con backlog, Rabbit entrega HIGH antes. Se documentan las consolas de RabbitMQ, Mailhog y webhook-tester (pasos de uso), diagramas Mermaid de flujo/hexágono, y se corrige el `recipient` de `requests.http` para Compose (`webhook-tester:8080`). README: deja de listar la prioridad como trabajo pendiente.
*   **Decisiones de Diseño**:
    *   **Una cola prioritaria vs tres colas**: se eligió [priority queues](https://www.rabbitmq.com/docs/priority) nativas. Menos topología, un solo listener, el dominio sigue sin conocer AMQP. Multi-cola (`…high|medium|low`) queda como alternativa si el negocio pidiera aislamiento de capacidad por prioridad.
    *   **Mapper en el adaptador, no en el enum**: el número AMQP es detalle de infraestructura. El enum de dominio permanece `LOW`/`MEDIUM`/`HIGH`; el switch vive en el sender. No se usa `ordinal()` para que reordenar constantes no cambie el contrato con el broker.
    *   **Prioridad en el evento de aplicación**: `NotificationSavedEvent(notificationId, priority)` evita un `findById` extra en el camino de publicación post-commit.
    *   **Caveat operativo**: la prioridad solo se nota con mensajes ready en cola; conviene prefetch moderado. Cambiar `x-max-priority` en un entorno ya levantado exige `docker compose down -v` (misma clase de `PRECONDITION_FAILED` que la DLQ).
*   **Tests**: `RabbitAmqpNotificationSenderTest` cubre el mapeo numérico; las IT de publicación actualizan la firma del puerto mockeado.
