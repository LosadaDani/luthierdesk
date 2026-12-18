# Guía de desarrollo

Cómo se construye y se prueba cada funcionalidad de LuthierDesk. Las reglas de construcción del código (DTO, mappers, inyección, errores...) están en `ARCHITECTURE_DECISIONS.md`; aquí está el **proceso**: responsabilidades de cada capa, orden de trabajo, pruebas, commits y organización en GitHub.

---

## 1. Arquitectura por capas

La estructura es Controller → Service → Repository → Entity (ver ADR-009).

### Controller

* Recibe las peticiones HTTP y valida el `RequestDTO` con `@Valid` (ADR-004).
* Invoca al Service y devuelve `ResponseEntity`.
* No contiene lógica de negocio.

### Service

* Implementa las reglas de negocio y valida las condiciones funcionales.
* Lanza las excepciones propias (ADR-006).
* Usa Repositories y Mappers.

Las reglas de negocio que no se pueden expresar con restricciones de la base de datos o de JPA se implementan siempre en el Service. Por ejemplo: comparar varios registros, aplicar lógica temporal o validar condiciones que afectan a varias entidades. No se usan restricciones JPA para resolverlas.

### Repository

* Acceso a la base de datos: consultas derivadas de Spring Data y JPQL cuando haga falta.
* No contiene lógica de negocio.

### Mapper

* Convierte entre DTO y entidad.
* No accede a la base de datos (ADR-002).

### DTO

* Nunca se exponen las entidades JPA (ADR-001).
* Mientras los casos de uso de creación y actualización compartan el mismo contrato de entrada, se reutiliza el mismo `RequestDTO`. Solo se crean DTO específicos cuando las necesidades funcionales sean distintas.

---

## 2. Flujo de desarrollo

Cada funcionalidad sigue este orden:

1. Revisar las reglas de dominio aplicables (`DOMAIN_RULES.md`).
2. Revisar las decisiones de arquitectura relacionadas (`ARCHITECTURE_DECISIONS.md`).
3. Entity.
4. Repository.
5. DTO.
6. Mapper.
7. Service.
8. Tests unitarios del Service (sección 4).
9. Controller.
10. Tests de integración del endpoint, con la matriz de roles (sección 4).
11. Swagger.
12. Revisión de código.
13. Actualización de la documentación afectada.
14. Pull request con `Closes #N`, fusionado en `main` con squash.

Los tests se escriben después de cada función con lógica, no se acumulan para el final. Las issues sin lógica de negocio no llevan tests propios (sección 4.0).

Antes de codificar un Epic se escribe su documento de dominio (`DOMAIN_<tema>.md`) y se añade al índice `DOMAIN_RULES.md`.

Cuando la funcionalidad añada o cambie un endpoint, antes de probarlo se revisa su protección: qué matcher de `SecurityConfig` lo cubre y si necesita una comprobación adicional en el Service. Si cambia el verbo o la ruta del endpoint, hay que cambiar también su matcher.

Al cerrar cada Epic se ejecutan las suites de Postman con los casos de ADMIN, LUTHIER y sin token.

---

## 3. Definition of Done

Una issue está terminada cuando:

* La funcionalidad está implementada y revisada.
* Swagger está actualizado.
* Si la issue tiene lógica de negocio, sus tests unitarios y de integración están escritos y en verde. En cualquier caso, los de las issues anteriores siguen en verde (`./mvnw test`).
* La documentación afectada está actualizada.
* El PR fusionado lleva `Closes #N` en su descripción.
* La issue está cerrada y figura como `Done` en el Project.

---

## 4. Tests

Los tests usan JUnit 5, Mockito, AssertJ y MockMvc (incluidos en `spring-boot-starter-test`, más `spring-security-test`), sobre H2 en memoria. Se ejecutan con `./mvnw test`.

### 4.0 Qué issues llevan tests

Una issue lleva tests propios cuando introduce **lógica de negocio**: una regla, una condición, un cálculo o una transformación que puede fallar por una rama concreta.

No llevan tests propios las issues sin lógica: entidades, enums y repositorios sin métodos propios. Un test de ese código solo comprobaría que Spring Data guarda y lee. Su mapeo (`@Enumerated`, `unique`, `length`) queda cubierto de dos formas: el contexto de Spring arranca en `./mvnw test` y Hibernate genera el esquema, y los tests de la primera issue que usa esa entidad (por ejemplo, el `409` por correo duplicado en E1-2) ejercitan la restricción real.

Cuando una issue sin lógica deja una restricción cuya prueba corresponde a una issue posterior, se anota en el documento de dominio para no olvidarla.

### 4.1 Qué se prueba en cada tipo de test

| Tipo | Qué arranca | Qué comprueba | Qué no ve |
|---|---|---|---|
| **Unitario** | Solo la clase probada; el resto son mocks | Las reglas de negocio y sus ramas; el orden de las comprobaciones | Los matchers de seguridad, `@Valid`, el formato HTTP de los errores, `@Transactional` |
| **Slice web** (`@WebMvcTest`) | Solo la capa web, con un controller de prueba | La conversión de excepciones a HTTP y el formato de `ErrorResponseDTO` | La seguridad (se desactivan los filtros), la base de datos |
| **Integración** (`@SpringBootTest` + MockMvc) | Toda la aplicación y la base H2 | Quién puede llamar a cada ruta, códigos HTTP y mensajes de error, `@Valid`, rollback transaccional | Cada rama de una regla de negocio (de eso se ocupan los unitarios) |

Los casos de prueba salen de las **reglas de dominio**, no de lo que el código ya hace. Lo que el código hace y ningún documento recoge se prueba como **caracterización**, con un comentario `CARACTERIZACIÓN` en el test, y se anota en el documento de dominio o en el backlog.

### 4.2 Dónde van los tests

* Los tests de una sola clase van en el paquete espejo de `src/main`. Por ejemplo, los de `GlobalExceptionHandler` van en `com.luthierdesk.exception`.
* Los tests de integración que recorren varias capas van en `com.luthierdesk.integration` y heredan de una clase base abstracta con las anotaciones comunes (`@SpringBootTest`, `@AutoConfigureMockMvc`, `@ActiveProfiles("test")`). Heredar las anotaciones permite compartir el contexto de Spring entre clases, y se crea con el primer test de este tipo.
* Los controllers de prueba (por ejemplo, el que lanza excepciones para probar el handler) viven en `src/test`, nunca en `src/main`.

### 4.3 Tests unitarios

* Una clase de test por clase probada. `@ExtendWith(MockitoExtension.class)`, sin Spring.
* `@Mock` para lo que toca el exterior (repositorios, otros Services, `PasswordEncoder`...). Los mappers van como `@Spy` inicializado (`= new XMapper()`).
* **Nombre del método:** `metodo_condicion_resultado`, por ejemplo `createUser_whenEmailExists_throwsResourceAlreadyExists`. La condición se omite cuando no la hay (`handleUnexpected_returns500WithFixedMessage`). Los identificadores van en inglés. Los tests no llevan `@DisplayName`: un solo nombre, sin un texto paralelo que pueda quedar desfasado.
* Estructura Given / When / Then. Cada test crea solo lo que el código bajo prueba lee.
* `verify(mock, never())` cuando el mock solo se lee; `verifyNoInteractions(mock)` cuando no debe tocarse. Si el **orden de las comprobaciones** importa, el test lo fija.
* `@ParameterizedTest` cuando una regla afecta a varios valores. El parámetro se usa en el cuerpo del test.
* `ArgumentCaptor` solo cuando el Service crea el objeto que se guarda.
* Mockito estricto: ningún `when` que el test no use.
* Importes con `isEqualByComparingTo("...")`, nunca `isEqualTo` sobre un `BigDecimal` (la escala cuenta). Las fechas son siempre fijas, nunca `now()`.
* Cuando dos caminos del código dan el mismo resultado visible (dos `409`, dos `403`...), el test comprueba además **lo que los distingue** (el `message`).

### 4.4 Tests de integración

* **Aislamiento:** la base de datos se limpia antes de cada test. Las clases de test no llevan `@Transactional`, porque ocultaría errores de `LAZY` y de transacción. Los ids nunca se escriben a mano: se usan los que devuelve `save`.
* **Independencia de la máquina:** ningún test depende del idioma, la zona horaria ni de variables de entorno. No se ejecutan en paralelo, porque comparten la misma base en memoria.
* **La matriz de roles:** para cada endpoint, un caso de ADMIN, de LUTHIER y sin token. **Cada grupo de rechazos lleva su control positivo de ADMIN** en la misma clase: un `403` solo cuenta si hay un caso de éxito que demuestre que la ruta funciona.
* Siempre se comprueba el `message` de los errores, además del `status`.
* **Transacciones:** el rollback se comprueba mirando la base de datos con los repositorios.

### 4.5 La ruptura de comprobación

Un test que nunca se ha visto fallar no demuestra nada. Para cada comprobación relevante:

1. Se **rompe a propósito la línea de `src/main`** que la protege: invertir una condición, cambiar una constante, quitar una anotación, cambiar el estado HTTP.
2. Se ejecuta y se comprueba que el test **cae, y por qué `assert`**.
3. Se revierte el cambio y se comprueba que `git diff HEAD -- src/main` queda vacío.

Si una ruptura **no cae**, no se arregla de inmediato: o falta un caso, o el código es redundante. Se anota cuál de las dos es.

### 4.6 Qué no se prueba y dónde se cubre

* Las restricciones por rol viven en `SecurityConfig`, no en los Services: se cubren solo con tests de integración.
* Las validaciones de Bean Validation de los DTO: integración (`@Valid`).
* La unicidad real y las consultas: base de datos (integración).
* El rollback de `@Transactional`: integración.
* La conversión de excepciones a HTTP y el formato de `ErrorResponseDTO`: slice web e integración.

---

## 5. GitHub

### 5.1 Epics, issues y sprints

* **Epics:** una issue por Epic con el label `epic`. Las issues de trabajo son sub-issues de su Epic.
* El **título** de cada issue de trabajo empieza por su código (`E0-1`, `E1-3`...). El código es estable; el número de GitHub (`#18`) lo asigna GitHub y es el que se usa en los commits.
* **Sprints = milestones** de GitHub (`S1`, `S2`...).
* **Labels:** `epic`, `v1`, `v2`, `repaso`, `nuevo`, `pantalla`, `seguridad`, `docs`.

### 5.2 GitHub Project

* Vista **Sprint actual:** Board filtrado por `milestone:S<n>`. Al abrir un sprint solo se cambia el filtro.
* Vista **Backlog:** tabla con todas las issues agrupadas por milestone.
* Columnas (`Status`): `Todo` → `In progress` → `Done`.
* **Una sola issue en `In progress` a la vez.**
* Al cerrarse la issue, el Project la pasa sola a `Done`.

### 5.3 Ramas y pull requests

* Cada issue se trabaja en su propia rama, creada desde `main` actualizado. Nombre: `<n.º de la issue>-<descripción-corta>`, en minúsculas, con guiones y sin tildes, por ejemplo `16-entidad-usuario`. El tipo no va en la rama: va en el título del PR.
* La rama llega a `main` con un pull request y **squash merge**: toda la rama queda como un solo commit. Tras fusionar se borra la rama.
* Los commits dentro de la rama son libres (llevan el tipo, pero no necesitan pie), porque no llegan a `main`.
* El título del PR es el mensaje del commit en `main`; su descripción lleva el pie `Closes #N`.
* Un cambio sin issue (una errata en un documento) puede ir directo a `main`.
* Este flujo rige desde el 17 de diciembre de 2026. Los commits anteriores, hechos directamente en `main`, no se reescriben.

### 5.4 Título del PR y tipos

Formato del título:

```
<tipo>: descripción breve en castellano
```

Ejemplo: PR con título `feat: entidad Usuario y roles` y descripción `Closes #16`.

| Tipo | Cuándo se usa |
|---|---|
| `feat` | Funcionalidad nueva, con sus tests y su documentación |
| `fix` | Corrección de un error |
| `test` | El PR solo añade o cambia tests |
| `docs` | Solo documentación |
| `refactor` | Reestructura el código sin cambiar su comportamiento |
| `chore` | Configuración, dependencias, build o ficheros del repositorio |

Reglas:

* **Un PR por issue** cuando sea posible. Si la issue necesita varios, solo el último lleva `Closes #N`; los anteriores llevan `Refs #N`.
* Todo PR que pertenece a una issue lleva su pie (`Refs #N` o `Closes #N`) en la descripción. Los cambios sin issue llevan solo el tipo y la descripción.
* `N` es el número de la issue en GitHub, no su código (`E0-2`). Los PR comparten numeración con las issues, así que el número del PR no coincide con el de la issue.
* La descripción va en castellano, en presente o infinitivo.
* GitHub cierra la issue cuando el PR con `Closes #N` se fusiona en `main`.

---

## 6. Entorno y documentación

### Entorno

* Spring Boot 3.5.6, Java 21 y Maven con wrapper. El proyecto se creó a mano en IntelliJ porque Spring Initializr solo ofrecía la versión 4.x.
* Perfiles `dev` y `test` desde el primer día. Un perfil `demo` se añadirá cuando haya algo que mostrar.

### Documentación

Todo el contenido de `docs/` es la fuente de verdad del proyecto:

| Documento | Contenido |
|---|---|
| `PROJECT_OVERVIEW.md` | Objetivo, alcance, stack, Epics y sprints |
| `ARCHITECTURE_DECISIONS.md` | Reglas de arquitectura y de construcción del código |
| `DEVELOPMENT_GUIDE.md` | Este documento: el proceso de trabajo |
| `DOMAIN_RULES.md` | Índice de los documentos de reglas de negocio (`DOMAIN_<tema>.md`) |

Los ficheros `CLAUDE.md` y `docs/BACKLOG.md` están en `.gitignore`: son de uso local y no se publican.