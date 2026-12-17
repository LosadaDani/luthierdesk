# Decisiones de arquitectura

Registro de las reglas de arquitectura y de construcción del código, con su motivo. Todo lo que figura aquí está aprobado y vigente. Si una regla cambia, se actualiza en este documento; el historial de cambios queda en Git.

Las decisiones de proceso (flujo de trabajo, commits, pruebas) están en `DEVELOPMENT_GUIDE.md`.

| ADR | Decisión |
|---|---|
| ADR-001 | DTO separados de las entidades |
| ADR-002 | Mapper manual |
| ADR-003 | Sin Lombok |
| ADR-004 | Validación en el `RequestDTO` |
| ADR-005 | Inyección por constructor |
| ADR-006 | Manejo de errores |
| ADR-007 | `LAZY` explícito en las relaciones |
| ADR-008 | `@Transactional` solo en operaciones con varias escrituras |
| ADR-009 | Simplicidad sobre complejidad |
 
---

## ADR-001 — DTO separados de las entidades

### Decisión

La API no expone entidades JPA. Se usan DTO independientes de tres tipos: `XRequestDTO` (entrada), `XResponseDTO` (salida) y `XSummaryDTO` (versión resumida de una entidad). El uso concreto del `SummaryDTO` se decide al llegar a la primera relación entre entidades.

### Motivo

Controlar qué datos entran y salen de la API y desacoplar su contrato del modelo de persistencia.
 
---

## ADR-002 — Mapper manual

### Decisión

La conversión entre entidad y DTO se escribe a mano en una clase `XMapper` anotada con `@Component`, sin librerías de mapeo. Los mappers no acceden a repositorios.

### Motivo

Entender y controlar la transformación completa. Sin acceso a repositorios, el mapper es una conversión pura: obtener las entidades relacionadas es responsabilidad del Service.
 
---

## ADR-003 — Sin Lombok

### Decisión

No se usa Lombok. Los constructores, getters y setters se escriben a mano.

### Motivo

Mantener el código explícito y entender qué genera la herramienta, sin dependencias que oculten código.
 
---

## ADR-004 — Validación en el `RequestDTO`

### Decisión

Las validaciones de entrada se declaran con Bean Validation en el `RequestDTO`. El Controller recibe el cuerpo con `@Valid`, y también su interfaz de documentación (`XControllerDocs`).

Cada restricción lleva un `message` propio en castellano: frase completa, con mayúscula inicial y punto final, que nombra el dato afectado. Por ejemplo: `@NotBlank(message = "El nombre de usuario es obligatorio.")`.

### Motivo

Mantener la validación de la entrada en el contrato de la API, junto a los datos que recibe, y no en el modelo de persistencia.

El texto por defecto de Bean Validation es genérico (por ejemplo, `must not be blank`): no dice qué dato falla y no tiene por qué estar en castellano. Con mensaje propio, la respuesta de error lo indica.
 
---

## ADR-005 — Inyección por constructor

### Decisión

Todas las dependencias se inyectan por constructor, no por campo.

### Motivo

Favorece la inmutabilidad, permite construir las clases sin Spring en las pruebas y es la forma que recomienda Spring.
 
---

## ADR-006 — Manejo de errores

### Contexto

La API debe responder a los errores con un formato único y sin exponer detalles internos.

### Decisión

* Los errores de negocio se representan con excepciones propias: `ResourceNotFoundException` (404) y `ResourceAlreadyExistsException` (409).
* Un `@RestControllerAdvice` (`GlobalExceptionHandler`) centraliza el tratamiento. La respuesta tiene siempre el formato `ErrorResponseDTO(timestamp, status, error, message, path)`.
* Los métodos del handler llevan el prefijo `handle`.
* Los errores de negocio (404 y 409) devuelven el mensaje de la excepción. Los errores de validación (400) devuelven los mensajes de los campos.
* El 409 por `DataIntegrityViolationException` y el 500 por `Exception` devuelven un mensaje fijo y genérico. Nunca se devuelve `getMessage()`, porque podría contener SQL u otros detalles internos.
* El error inesperado se registra con SLF4J solo en el handler. Los Services no registran errores.
* Los mensajes están en castellano, con tildes y punto final.

### Alternativas descartadas

* **Devolver `getMessage()` también en el 409 de integridad y en el 500.** Más informativo, pero expone detalles internos de la base de datos y del código.
* **Registrar el error en los Services.** Repetiría el registro en varios puntos; el handler es el único sitio por el que pasan todos los errores.

### Consecuencias

* Las excepciones técnicas de Spring (JSON mal formado, tipo de parámetro incorrecto, falta de parámetros...) no tienen todavía handler propio. Se añadirán en E1-3.
* Con el handler de `Exception` actual, una petición a una URL inexistente no devuelve 404: un test que lo comprueba falla. Está anotado en la issue #18 (E1-3).
* Las excepciones de seguridad (credenciales incorrectas, acceso denegado) se tratarán en E1-3 y E1-5/E1-6.

---

## ADR-007 — `LAZY` explícito en las relaciones

### Contexto

En JPA, las relaciones `@ManyToOne` y `@OneToOne` son `EAGER` por defecto, mientras que `@OneToMany` y `@ManyToMany` ya son `LAZY`. Con `EAGER`, cargar una entidad carga también las entidades relacionadas aunque el caso de uso no las necesite.

### Decisión

Toda relación declara `fetch = FetchType.LAZY` de forma explícita. Aplica desde la primera relación entre entidades.

### Consecuencias

* Una entidad relacionada solo se carga cuando se accede a ella.
* El mapeo a DTO se hace dentro del Service, antes de que termine la transacción, para evitar `LazyInitializationException`.

---

## ADR-008 — `@Transactional` solo en operaciones con varias escrituras

### Decisión

`@Transactional` se usa en las operaciones de negocio que realizan varias escrituras dependientes entre sí.

### Motivo

Garantizar que todas las modificaciones se completan o que, si hay un error, no queda ningún cambio parcial en la base de datos. Una operación con una sola escritura ya es atómica por sí misma, así que no necesita la anotación.
 
---

## ADR-009 — Simplicidad sobre complejidad

### Decisión

La arquitectura es simple y por capas (Controller → Service → Repository → Entity). No se incorporan librerías ni patrones adicionales (MapStruct, CQRS, Clean Architecture, microservicios...) salvo que aporten un beneficio claro al proyecto.

### Motivo

Mantener un proyecto comprensible y coherente, donde cada tecnología añadida se entienda y esté justificada.