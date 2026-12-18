# LuthierDesk — Visión general del proyecto

> Gestión de un taller de lutheria. Documento vivo: recoge la idea, las decisiones, las tecnologías, el alcance de la v1, los sprints y el catálogo de funcionalidades posibles.
>
> **Estado: definición de la v1 cerrada (24 de noviembre de 2026).** El avance de cada issue está en el GitHub Project. Lo decidido está marcado como "Decidido"; lo demás es propuesta.

## 1. Idea inicial

### Qué es
Una aplicación para organizar un taller de lutheria: desde el catálogo de tareas con sus precios hasta la factura final, pasando por presupuestos, hojas de taller, clientes e instrumentos, el seguimiento del estado de cada trabajo y **la planificación: qué cliente es el siguiente y cuánto tiempo de espera hay**.

### Para qué existe (Decidido)
- Es un proyecto personal para profundizar en Spring Boot, con un dominio (un taller) lo bastante real como para tener reglas de negocio con sentido. La v1 no incluye despliegue.
- Prioridad: **Spring Security primero**: seguridad de la API (JWT, login, 401/403), cadena de seguridad de las pantallas (formulario, sesión, CSRF) y tests automáticos (unitarios y de integración).

### Nombre (Decidido)
**LuthierDesk** (código: `luthierdesk`, paquete base `com.luthierdesk`, en minúsculas).

### Flujo de negocio central
```
Cliente (ficha) + instrumento ──► Recepción = se crea el EXPEDIENTE (fecha y hora de entrada)
        │
        ▼
   Presupuesto del expediente (tareas del catálogo × precio, con tiempo estimado)
        │                         └─► rechazado: expediente "devuelto sin reparar" (no entra en la cola)
        │ aceptado
        ▼
   Cola de trabajo (orden de entrada) ──► Calendario con fechas estimadas
        │ le toca el turno
        ▼
   Hoja de taller (faenas realizadas, tiempos reales, materiales)
        │ cerrada
        ▼
   Factura (generada desde la hoja)
        │
        ▼
   Entrega del instrumento / cobro
```

### Modelo de dominio inicial (Decidido el esquema; detalle en cada sprint)
- **`Cliente`**: ficha de datos (contacto y fiscales). **No tiene login en la v1.** Lo crean ADMIN o LUTHIER.
- **`Instrumento`**: pertenece a un cliente (tipo, marca, modelo, nº de serie, año, observaciones).
- **`Tarea`** (catálogo): nombre, categoría, precio y **tiempo estimado**.
- **`Expediente`**: entidad central. Se crea al **recibir el instrumento** (la recepción es implícita en el expediente) y lo acompaña hasta la entrega. Lleva la fecha de entrada, el estado y los enlaces al presupuesto, la hoja de taller y la factura. Un expediente por cada entrada de un instrumento en el taller.
- **`Presupuesto`** (con líneas): cuelga de un expediente. Un presupuesto rechazado no es un trabajo: el expediente nunca llega a la cola.
- **`HojaTaller`** (con faenas): el trabajo realizado, con tiempos reales y materiales.
- **`Factura`** (con líneas): generada desde una hoja cerrada.
- **`AppUser`** con rol ADMIN o LUTHIER (en el enum, `ROLE_ADMIN` y `ROLE_LUTHIER`). **No se vincula a ninguna otra entidad** en la v1.

Estados del expediente (a definir en detalle en el sprint de Expedientes): recibido, con presupuesto, pendiente de empezar, en reparación, en espera, listo, entregado, devuelto sin reparar. Entra en la cola al pasar a "pendiente de empezar" (presupuesto aceptado).

### Cola de trabajo y calendario (idea del desarrollador)
Dos piezas que se alimentan una de otra:

1. **Cola de trabajo**: lista ordenada de los expedientes pendientes según la entrada, para consultar de un vistazo **de qué cliente es el siguiente**.
2. **Calendario de carga**: como cada tarea del catálogo lleva un tiempo estimado, la suma de los trabajos por delante da una **estimación del tiempo de espera**: cuándo se empezaría y se terminaría cada trabajo, y cuándo podría entrar uno nuevo.

Reglas de partida (a validar al llegar al sprint):
- El orden por defecto es la **fecha de entrada** (primero en llegar, primero en salir).
- El tiempo estimado de un trabajo es la suma de los tiempos estimados de las tareas de su presupuesto aceptado.
- Un trabajo ya empezado cuenta solo por el tiempo que le queda (estimado menos el registrado en su hoja de taller).
- El calendario reparte esas horas sobre la **capacidad del taller**: horas útiles por día, días laborables, festivos y vacaciones. **En la v1 hay un único luthier y la capacidad es del taller** (decidido); la capacidad por luthier queda para una versión posterior.
- Las fechas estimadas de inicio y fin **no se guardan: se calculan al consultar**. Lo que sí hay que guardar es el orden manual de la cola (un campo de posición), que se decide en su sprint.
- El luthier puede alterar el orden de forma manual (urgencias) y aparcar un trabajo mientras espera material o la respuesta del cliente, sin que pierda su turno original.

### Roles de la v1 (Decidido)
| Rol | Qué hace |
|---|---|
| ADMIN | Gestiona todo: catálogo de precios y tiempos, capacidad y calendario laboral, usuarios luthier, ajustes |
| LUTHIER | Día a día: crea clientes e instrumentos, recibe instrumentos, presupuestos, cola, hojas de taller, facturas |
| (sin token) | Solo la parte pública (login) |

El rol CLIENTE (con login para ver sus instrumentos, presupuestos y fecha estimada de entrega) **no está en la v1**: queda para el Epic de acceso de clientes (E9). Probablemente los clientes nunca se creen su propia cuenta; lo decidiremos entonces.

## 2. Tecnologías

Lo que dice "a confirmar" se decide al llegar a su sprint.

| Área | Tecnología | Estado |
|---|---|---|
| Lenguaje / framework | Java 21 + Spring Boot 3.5.6 | Decidido |
| Capas | Entity → Repository → Service → Controller, arquitectura simple por capas (sin Lombok, MapStruct, CQRS, etc.) | Decidido |
| Seguridad | **Spring Security**: autenticación, roles, autorización por ruta y por método, hashing de contraseñas (BCrypt) | Decidido (primer bloque) |
| Autenticación de la API | JWT sin estado con jjwt 0.12.6 y `JWT_SECRET` por entorno, sin valor por defecto. Caducidad corta y configurable (el valor, en E1-3) | Decidido |
| Autenticación de las pantallas | **Dos `SecurityFilterChain`** con `securityMatcher`: JWT sin estado para `/api/**` (CSRF desactivado) y formulario de login con sesión y CSRF activado para las pantallas Thymeleaf. Patrón documentado por Spring Security para aplicaciones que sirven a un navegador y a clientes de API. Los Controllers web llaman a los mismos Services que la API | Decidido |
| Persistencia | Spring Data JPA + Hibernate | Decidido |
| Base de datos | H2 en la v1; una base de datos real más adelante | H2 decidido; la real, a confirmar |
| Perfiles | `dev` y `test` desde el primer día. `ddl-auto` y consola H2 se configuran por perfil | Decidido |
| Migraciones | Sin Flyway/Liquibase en la v1 (el esquema lo genera Hibernate) | Decidido para la v1 |
| Validación | Bean Validation (`spring-boot-starter-validation`) | Decidido |
| Manejo de errores | `@RestControllerAdvice` con `ErrorResponseDTO(timestamp, status, error, message, path)`, mensajes en castellano y handlers también para `DataIntegrityViolationException` y para `Exception` | Decidido |
| Documentación de la API | springdoc-openapi 2.8.9 | Decidido |
| Fechas y horas | `java.time` y un bean `Clock` inyectable (para poder probar las fechas) | Decidido |
| Frontend | Thymeleaf + `thymeleaf-extras-springsecurity6` (para `sec:authorize` en las plantillas). **Las pantallas se hacen sprint a sprint**, no al final. Claude Code escribe el HTML y el CSS; el desarrollador, los Controllers web | Decidido |
| Pruebas | **Tests unitarios (Mockito) y de integración (MockMvc + `spring-security-test`), escritos por el desarrollador, después de cada función con lógica de negocio**; suites Postman (`docs/reviews/*-postman-cases.md`) con Claude Code al cerrar cada Epic | Decidido (método) |
| Maven wrapper | Generado con `mvn wrapper:wrapper` y comprobado desde el primer día | Decidido |
| Generación de PDF | Una librería de PDF (OpenPDF o HTML→PDF) | A confirmar (después de la v1) |
| Email | Spring Mail | A confirmar (después de la v1) |
| Tareas programadas | `@Scheduled` | Opcional |
| Control de versiones | Git + GitHub Projects (Epics e issues); una rama por issue, con PR y squash merge a `main` | Decidido |

### Dependencias del `pom.xml` (Decidido)
`spring-boot-starter-web`, `-data-jpa`, `-security`, `-validation`, `-thymeleaf`, `thymeleaf-extras-springsecurity6`, `springdoc-openapi-starter-webmvc-ui` 2.8.9, `spring-boot-devtools` (runtime, opcional), `h2` (runtime), `jjwt-api`, `jjwt-impl` y `jjwt-jackson` 0.12.6, y para pruebas `spring-boot-starter-test` y `spring-security-test`. `groupId` y paquete `com.luthierdesk`, `artifactId` `luthierdesk`.

### Convenciones técnicas (Decidido)
- **Decisiones de método:** DTO separados de las entidades, mapper manual (`@Component`, sin acceso a repositorios), sin Lombok, inyección por constructor, validación en el `RequestDTO` (`@Valid` en el Controller y en su interfaz de documentación), `LAZY` explícito en las relaciones, `@Transactional` solo en operaciones con varias escrituras. Cada una está en `ARCHITECTURE_DECISIONS.md`.
- **Paquetes** (en minúsculas): `controller`, `controller.documentation`, `controller.web`, `service`, `service.impl`, `repository`, `model.entity`, `model.enums`, `model.dto`, `mapper`, `exception`, `security` y `config`.
- **Nombres:** `XRequestDTO`, `XResponseDTO`, `XSummaryDTO`, `XMapper`, `XService`/`XServiceImpl`, `XController`/`XControllerDocs`; rutas `/api/<plural-en-kebab>`. Los métodos de los handlers de excepciones llevan el prefijo `handle`.
- **Mensajes de error:** en castellano, con tildes y punto final. Formatos: "<Recurso> con identificador {id} no encontrado/a." (404), "Ya existe un/a X con el/la <campo> indicado/a." (409), "No tienes permiso para …" (403).
- **Mensajes de validación:** cada restricción de Bean Validation lleva un `message` propio en castellano, frase completa con punto final, que nombra el dato afectado.
- **Seguridad:** matchers por verbo (con HEAD añadido a cada GET restringido a un rol), 401 y 403 en JSON, `CurrentUserProvider` para el usuario actual, y `spring.web.locale=es_ES` con `fixed` para que los mensajes de Spring Security salgan en castellano.
- **Datos de ejemplo:** `DevDataInitializer` con `@Profile("dev")`, contraseñas cifradas con el `PasswordEncoder` y **un usuario por rol desde el primer día**, para poder probar los 403.

### Nota sobre facturación
Como la v1 no se despliega, no hace falta cumplir toda la normativa de facturación electrónica. Aun así conviene practicar las reglas que cualquier sistema serio respeta: **numeración correlativa por serie, factura inmutable una vez emitida (se corrige con una rectificativa), desglose de IVA y datos fiscales de emisor y cliente**. Si algún día se quisiera usar de verdad, habría que revisar los requisitos legales vigentes.

## 3. Alcance de la v1, Epics y sprints

> Convención: `E<n>` para Epics, `E<n>-<m>` para issues. **Cada issue incluye su código, sus tests unitarios y de integración (cuando tiene lógica de negocio) y su pantalla Thymeleaf cuando la tenga.** Antes de cada sprint se escribe un documento de dominio corto (`DOMAIN_<tema>.md`, indexado en `DOMAIN_RULES.md`) con las reglas, estados y casos límite. Las issues marcadas *(repaso)* retoman temas ya trabajados; las marcadas *(nuevo)*, temas nuevos.

### Qué entra en la v1
El flujo completo de punta a punta, con la parte pesada recortada: base, seguridad, clientes e instrumentos, catálogo con tiempos, expedientes, presupuestos, hoja de taller, cola con planificación y facturación.

### Qué queda para después de la v1
PDF y email (presupuesto y factura), fotos del instrumento, histórico de precios, vista de calendario (semana/mes), acceso de clientes (E9), cambio y recuperación de contraseña, cambio forzado de contraseña en el primer login, baja y consulta de usuarios, capacidad por luthier, y todo E10.

### Epics (v1 marcados con ✅)

**E0 — Base del proyecto** ✅
- E0-1 Crear proyecto Spring Boot desde el `pom.xml`, estructura de paquetes por capas, perfiles `dev` y `test`, Maven wrapper correcto
- E0-2 Manejo global de errores y formato de respuesta de error (incluidos `DataIntegrityViolationException` y `Exception`)
- E0-3 Documentación inicial (`docs/` con `PROJECT_OVERVIEW.md`, `ARCHITECTURE_DECISIONS.md`, `DEVELOPMENT_GUIDE.md` y `DOMAIN_RULES.md`, que indexa los documentos `DOMAIN_<tema>.md`; y, solo en local, `CLAUDE.md` y `BACKLOG.md`, este último para ideas, mejoras y bugs sin issue)
- E0-4 `DevDataInitializer` con `@Profile("dev")` y datos de ejemplo del taller (un usuario por rol, contraseñas cifradas)

**E1 — Seguridad (Spring Security)** ✅ ⭐ primer bloque
- E1-1 *(repaso)* Entidad `AppUser` y roles (ADMIN, LUTHIER)
- E1-2 *(repaso)* Alta de usuarios (el ADMIN crea luthiers) y hash de contraseñas. La contraseña inicial la genera el sistema, de forma sencilla (la mejora, en la v2); conviene que use una fuente segura y longitud suficiente
- E1-3 *(repaso)* Login y emisión de JWT con caducidad corta y configurable
- E1-4 *(repaso)* Filtro de autenticación y `SecurityFilterChain` de la API
- E1-5 Autorización por ruta y por método (`@PreAuthorize`)
- E1-6 *(repaso)* Respuestas 401/403 personalizadas en JSON
- E1-7 **(nuevo)** Segunda cadena de seguridad para las pantallas (formulario de login, sesión, CSRF) y plantilla base con `sec:authorize`
- E1-8 **(nuevo)** Tests de seguridad: unitarios del servicio JWT, y de integración con MockMvc y `spring-security-test` (ADMIN, LUTHIER, sin token), más la suite Postman
- *Para después de la v1:* cambio y recuperación de contraseña, cambio forzado en el primer login, logout con revocación

**E2 — Clientes e instrumentos** ✅
- E2-1 Entidad `Cliente` (datos de contacto y fiscales), CRUD y pantallas
- E2-2 Entidad `Instrumento` ligada a cliente, CRUD y pantallas
- E2-3 Búsqueda y filtros (por nombre, tipo de instrumento)
- E2-4 Historial de intervenciones por instrumento *(se completa cuando existan los expedientes)*

**E3 — Catálogo de tareas, precios y tiempos** ✅
- E3-1 Entidad `Tarea` (nombre, categoría, descripción, precio) y pantallas
- E3-2 Categorías por tipo de instrumento (guitarra clásica, eléctrica, violín…)
- E3-3 Gestión de precios (solo ADMIN) y activación/desactivación de tareas
- E3-4 **Tiempo estimado por tarea**, base de la planificación
- *Para después de la v1:* histórico de precios

**E4 — Expedientes (recepción y estados)** ✅
- E4-1 Entidad `Expediente` y recepción del instrumento (fecha y hora de entrada, estado en que llega)
- E4-2 Estados del expediente con transiciones válidas
- E4-3 Listado de expedientes y de instrumentos presentes en el taller
- E4-4 Cierre de E2-4: historial de intervenciones por instrumento

**E5 — Presupuestos** ✅
- E5-1 Entidad `Presupuesto` y líneas (tarea, cantidad, precio aplicado, descuento), ligado a un expediente
- E5-2 Estados del presupuesto (borrador, enviado, aceptado, rechazado, caducado) y su efecto en el expediente
- E5-3 Cálculo de totales e IVA
- E5-4 Tiempo estimado total del presupuesto
- *Para después de la v1:* PDF, envío por email

**E6 — Hoja de taller** ✅
- E6-1 `HojaTaller` y faenas realizadas (tarea, tiempo real, materiales usados)
- E6-2 Cierre de la hoja y paso del expediente a "listo"

**E7 — Cola de trabajo y calendario** ✅ ⭐ funcionalidad propia del taller
- E7-1 Cola de trabajo: expedientes pendientes ordenados por fecha de entrada
- E7-2 Consulta "siguiente trabajo"
- E7-3 Reordenación manual (urgencias) con control de concurrencia
- E7-4 Aparcar y reanudar un trabajo sin perder el turno
- E7-5 Capacidad del taller (horas por día, días laborables), solo ADMIN
- E7-6 Festivos y vacaciones
- E7-7 Servicio de planificación: inicio y fin estimados de cada trabajo (con pruebas unitarias de fechas fijas y `Clock`)
- E7-8 Estimación para un trabajo nuevo: "si entra hoy, ¿cuándo estaría listo?"
- E7-9 Suite de pruebas de la cola y la planificación
- *Para después de la v1:* vista de calendario semana/mes

**E8 — Facturación** ✅
- E8-1 Entidad `Factura` y líneas, generadas desde una hoja cerrada
- E8-2 Series y numeración correlativa
- E8-3 Inmutabilidad de la factura emitida y rectificativas
- E8-4 Estado de cobro (pendiente, pagada, parcial) y listado de impagadas
- *Para después de la v1:* PDF, envío por email

**E9 — Acceso de clientes** (después de la v1)
- Rol CLIENTE con login, propiedad de los datos (un cliente solo accede a lo suyo), "mis instrumentos", presupuestos, facturas y fecha estimada de entrega (nunca datos de otros clientes de la cola)

**E10 — Extras** (según apetezca)
- Ver catálogo de funcionalidades (§4)

### Sprints de la v1 (un chat por sprint)
| Sprint | Contenido |
|---|---|
| S1 | E0 + E1-1 a E1-4 (usuario, hash, login, JWT, filtro) |
| S2 | E1-5 a E1-8 (autorización, 401/403, cadena de las pantallas, tests de seguridad) |
| S3 | E2 (clientes e instrumentos) |
| S4 | E3 (catálogo, precios, tiempos) |
| S5 | E4 (expedientes y recepción) |
| S6 | E5 (presupuestos) |
| S7 | E6 (hoja de taller) |
| S8 | E7-1 a E7-4 (cola, siguiente, reordenar, aparcar) |
| S9 | E7-5 a E7-9 (capacidad, festivos, planificación, estimación, suite) |
| S10 | E8 (facturación) |

El expediente (E4) va **antes** que los presupuestos (E5), porque el presupuesto cuelga del expediente. La cola (E7) va después del tiempo estimado (E3-4, E5-4) y de los estados (E4-2).

## 4. Funcionalidades posibles (catálogo de ideas)

Ninguna está comprometida; sirven de cantera para E10 y para enriquecer los Epics anteriores.

### Planificación (amplía E7)
- **Aviso de sobrecarga**: alertar cuando la fecha estimada de un trabajo supera la fecha prometida al cliente.
- **Fecha prometida** guardada al aceptar el presupuesto, comparada con la estimada actual.
- **Margen de seguridad** configurable (un porcentaje sobre las estimaciones).
- **Tiempo estimado frente a tiempo real**: ajustar el catálogo con los datos de las hojas cerradas.
- **Prioridades** (normal, urgente, con fecha límite) con reglas claras de cómo alteran el orden.
- **Bloques no laborables puntuales**: una tarde libre, una cita médica, una feria.
- **Trabajos que pueden ir en paralelo** (por ejemplo, barniz secando).
- **Capacidad por luthier** y **resumen semanal**.

### Gestión del taller
- **Plantillas de presupuesto** por trabajo habitual (puesta a punto, cambio de trastes, refrete, cejuela/puente, grieta, barnizado).
- **Pack de tareas** con precio cerrado.
- **Tarifa por horas + materiales** o precio cerrado, configurable por tarea.
- **Materiales y consumibles**: inventario con stock mínimo y aviso.
- **Proveedores** y pedidos de material.

### Instrumentos
- **Ficha técnica**: escala, calibre de cuerdas, tipo de trastes, altura de acción, afinación habitual.
- **Registro del estado a la entrada** con fotos y daños previos.
- **Mantenimiento recomendado**: recordatorio al cliente cada X meses (`@Scheduled`).
- **Instrumentos propios del taller** (en venta, depósito, alquiler).

### Clientes y comunicación
- **Notificaciones por email** al cambiar el estado o la fecha estimada.
- **Aviso de instrumento sin recoger** pasados N días.
- **Aceptación de presupuesto por enlace** con token de un solo uso.
- **Valoración** del cliente tras la entrega.
- **Protección de datos**: exportar y borrar los datos de un cliente.

### Facturación y dinero
- **Anticipos y señales**, **descuentos**, **rectificativas** y abonos.
- **Informes de ingresos** por periodo, tarea o tipo de instrumento.
- **Exportación** de facturas a CSV para la gestoría.

### Informes y análisis
- Tareas más frecuentes, tiempo medio de reparación, tasa de aceptación de presupuestos, clientes con más facturación.
- Panel del luthier: trabajos en curso, retrasados y pendientes de cobro.

### Seguridad y auditoría (encaja con E1)
- **Registro de auditoría**: quién cambió un precio, cerró una hoja, reordenó la cola o emitió una factura.
- **Rate limiting del login** y bloqueo temporal tras intentos fallidos.
- **Refresh tokens** y revocación de sesiones.
- **Roles más finos** (por ejemplo, AYUDANTE que registra faenas pero no toca precios ni facturas).
- **Proveedor de identidad externo (OIDC)**, como en entornos de empresa.

### Calidad técnica
- **Paginación y ordenación** en todos los listados.
- **Optimistic locking** (`@Version`) en hojas de taller y en el orden de la cola.
- **Borrado lógico** de clientes e instrumentos.
- **Perfiles de despliegue** (dev/test/prod) con secretos por variable de entorno.
- **Pruebas diferenciales** al refactorizar.

## 5. Decisiones

### Cerradas
| Decisión | Resultado |
|---|---|
| Entidad central | `Expediente`, creado en la recepción |
| Roles de la v1 | ADMIN y LUTHIER; el cliente es una ficha sin login |
| `AppUser` vinculado a otra entidad | No |
| Quién crea los usuarios | El ADMIN crea los luthiers; los luthiers crean clientes |
| Contraseña inicial | Generada por el sistema, sencilla; mejora en la v2 |
| Capacidad del calendario | Del taller, con un único luthier en la v1 |
| Autenticación | Dos cadenas: JWT para `/api/**`; formulario con sesión y CSRF para las pantallas |
| Versión de Java/Spring Boot | Java 21, Spring Boot 3.5.6 |
| Paquete base | `com.luthierdesk` |
| Perfiles | `dev` y `test` desde el principio |
| Migraciones | Sin Flyway en la v1 |
| Frontend | Thymeleaf, sprint a sprint |
| Tests | Los escribe el desarrollador, tras cada función con lógica de negocio |
| Ramas | Una rama por issue, con PR y squash merge a `main` |
| Prefijo de los métodos de los handlers de excepciones | `handle` |

### Pendientes
| # | Decisión | Cuándo |
|---|---|---|
| 1 | Valor de la caducidad del JWT | E1-3 (S1) |
| 2 | Estados exactos del expediente y su relación con los del presupuesto | S5 |
| 3 | ¿Precio por tarea fijo, por horas o ambos? | S4 |
| 4 | Unidad del tiempo estimado (minutos u horas) y si puede ajustarse por presupuesto | S4 |
| 5 | Orden de la cola: ¿fecha de entrada o fecha de aceptación del presupuesto? | S8 |
| 6 | Cómo guardar el orden manual de la cola | S8 |
| 7 | Un expediente por instrumento; varios instrumentos del mismo cliente = varios expedientes (propuesta) | S5 |
| 8 | Base de datos real, librería de PDF y email | Después de la v1 |