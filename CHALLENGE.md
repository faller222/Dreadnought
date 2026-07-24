# Prueba Técnica Java Senior
## Servicio de Notificaciones Distribuido

* **Nivel:** Senior
* **Plazo:** 7 días corridos desde la recepción de este documento
* **Modalidad:** Individual — trabajo asincrónico en repositorio GitHub personal
* **Entregable:** URL del repositorio GitHub por email al referente de XXXX

---

### XXXX | Prueba Técnica — Java Senior Confidencial

---

### 1. Contexto y objetivo

En xxxx construimos soluciones para empresas que necesitan integrar capacidades modernas sobre sistemas existentes. Este ejercicio simula una situación real: diseñar e implementar un servicio de notificaciones que pueda recibir solicitudes desde múltiples orígenes, procesarlas de forma asincrónica y despacharlas a distintos destinos.

El objetivo de la prueba no es que el proyecto esté "terminado" en el sentido de ser un producto de producción. El objetivo es observar cómo tomás decisiones de diseño, cómo estructurás el código, qué priorizás cuando el tiempo es acotado y cómo comunicás tus elecciones.

> No se espera perfección. Se espera razonamiento claro, decisiones justificadas y código que refleje tu forma de trabajar.

---

### 2. Descripción del Sistema

Deberás construir un servicio REST que actúe como hub de notificaciones. El flujo básico es el siguiente:

* Un cliente externo envía una solicitud de notificación vía HTTP POST.
* El servicio valida y autentica la solicitud.
* La notificación se encola internamente para procesamiento asincrónico.
* Un componente de despacho consume la cola y envía la notificación por al menos dos canales distintos.
* Los errores de despacho se manejan con reintentos y registro de fallos.

#### 2.1. Canales de despacho requeridos

El sistema debe soportar al menos dos de los siguientes canales. La elección queda a criterio del candidato y debe ser justificada en el README:

* **Log estructurado (JSON)** — canal mínimo requerido, debe estar siempre presente.
* **Entrega HTTP a otro Servicio** — llamada POST a una URL configurable por notificación.
* **Email** — envío vía SMTP (puede usarse un servidor de prueba como Mailhog).

#### 2.2. Modelo de datos sugerido

La solicitud de notificación debe contener al menos los siguientes campos. El candidato puede extender el modelo si lo considera necesario:

| Campo | Tipo | Descripción |
| :--- | :--- | :--- |
| `recipient` | String | Destino de la notificación (email, URL, etc.) |
| `channel` | Enum | Canal de despacho: `LOG`, `SERVICE`, `EMAIL` |
| `subject` | String | Asunto o título de la notificación |
| `body` | String | Contenido del mensaje |
| `priority` | Enum | Prioridad: `LOW`, `MEDIUM`, `HIGH` |
| `metadata` | Map<String,String> | Campos adicionales opcionales |

---

### 3. Requisitos Técnicos

#### 3.1. Stack tecnológico

* **Java 17 o superior.**
* **Spring Boot 3.x** para la capa REST y orquestación general.
* **Maven o Gradle** como build tool — a elección del candidato.
* **Docker y Docker Compose** para levantar todos los componentes necesarios.
* **Base de datos relacional** (PostgreSQL recomendado) para persistir las notificaciones y su estado.

#### 3.2. Funcionalidades requeridas

##### Autenticación
* El endpoint de creación de notificaciones debe estar protegido.
* Justificar el mecanismo de autenticación seleccionado.

##### Validación
* Validación de campos obligatorios con mensajes de error descriptivos.

##### Procesamiento
* Las notificaciones deben procesarse de forma asíncrona.
* Diseño escalable.

##### Resiliencia
* El sistema debe reintentar el despacho fallido al menos una vez.
* Las notificaciones fallidas deben quedar registradas.
* El servicio REST debe continuar funcionando aunque el sistema de despacho esté degradado.

##### Observabilidad
* Definir la observabilidad de los componentes.
* Logs estructurados que permitan trazar el ciclo de vida de una notificación.

#### 3.3. Tests

Se espera cobertura de tests en al menos dos niveles:

* Tests unitarios sobre la lógica de negocio.
* Al menos un test de integración sobre el endpoint REST principal.

> No se evalúa cobertura del 100%. Se evalúa que los tests aporten valor real: que fallen cuando el código está roto y que documenten el comportamiento esperado.

---

### 4. Repositorio y Proceso de Trabajo

El uso del repositorio es parte de la evaluación. No es un detalle menor: en Sagant el historial de commits es una herramienta de comunicación entre el equipo.

#### 4.1. Requerimientos del repositorio

* El repositorio debe ser público en GitHub y creado específicamente para esta prueba.
* Se valorará la calidad de los commits sobre el repositorio.
* Se valorará el uso de ramas para separar funcionalidades, aunque no es obligatorio.

#### 4.2. README — documento central


El README es tan importante como el código. Debe incluir obligatoriamente las siguientes secciones:

| Sección | Contenido esperado |
| :--- | :--- |
| **Cómo levantar el proyecto** | Pasos exactos para correr el sistema desde cero usando Docker Compose. Debe funcionar en una máquina sin configuración previa. |
| **Precondiciones** | Herramientas requeridas con versiones mínimas (Docker, Java, Maven/Gradle, etc.). |
| **Credenciales de prueba** | API keys, usuarios, contraseñas o tokens necesarios para probar el sistema. |
| **Decisiones de diseño** | Por qué elegiste la arquitectura que elegiste. Qué alternativas consideraste y por qué las descartaste. |
| **Trade-offs y limitaciones** | Qué dejaste afuera conscientemente y por qué. Qué harías diferente con más tiempo. |
| **Consideración sobre Jakarta EE** | Si este servicio debiera deployarse en un servidor de aplicaciones Jakarta EE (como WildFly), ¿qué cambiarías en el diseño y por qué? |

> *La sección de consideración sobre Jakarta EE es obligatoria aunque no tengas experiencia previa con esa tecnología. Es una pregunta de diseño, no de implementación — queremos ver cómo razonás sobre algo que quizás no conocés.*

---

### 5. Criterios de Evaluación

La evaluación tiene en cuenta que el tiempo disponible es acotado. Se prioriza la calidad de las decisiones sobre la cantidad de features implementadas.


### 6. Condiciones de Entrega

* Enviar la URL del repositorio GitHub por email al referente de Sagant antes de que venzan los 7 días.
* El repositorio debe estar público y el proyecto debe correr con `docker-compose up` desde la raíz.
* Si no llegás a completar alguna funcionalidad, indicarlo explícitamente en el README con una breve explicación.
* No se aceptan entregas por fuera del repositorio (no enviar ZIPs ni archivos adjuntos).

> *Ante cualquier duda sobre el enunciado, escribir al referente de Sagant. Preferimos una pregunta a tiempo que una interpretación incorrecta que afecte la entrega.*
