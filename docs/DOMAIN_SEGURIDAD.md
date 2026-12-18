# Dominio: seguridad (Epic E1)

Reglas de usuarios, roles y autenticación de la API. Este documento cubre el Sprint 1 (E1-1 a E1-4) y se amplía en el Sprint 2 (autorización, respuestas 401/403, pantallas y tests de seguridad).

Lo que figura en **Reglas** está decidido. Lo marcado como **Por decidir** se cierra en la issue indicada.

## AppUser (E1-1)

* La entidad se llama `AppUser` y su tabla `app_user`. No se llama `Usuario` para no confundirse con `User` de Spring Security, y porque en E9 un cliente tendrá un `AppUser` para acceder a su panel. La tabla no puede llamarse `user`, palabra reservada en varias bases de datos (entre ellas H2).
* Campos: `id`, `email`, `password` (hash BCrypt) y `role`.
* El `email` es el identificador de login y es único.
* Cada usuario tiene **un solo rol**, un enum `Role` guardado como texto: `ROLE_ADMIN` o `ROLE_LUTHIER`. El rol `CLIENTE` se añadirá con el acceso de clientes (E9).
* Las authorities se construyen con el nombre del enum, y los matchers usan `hasRole("ADMIN")` y `hasRole("LUTHIER")`, que añaden el prefijo `ROLE_` por sí solos. Nunca se escribe `hasRole("ROLE_ADMIN")`: Spring Security lo rechaza.
* No hay campo `enabled` en la v1: la baja de usuarios es posterior a la v1.
* El `AppUser` no se vincula a ninguna otra entidad.
* La contraseña nunca se guarda en claro ni se devuelve, salvo la contraseña inicial en la respuesta del alta (E1-2).

## Alta de usuarios (E1-2)

* El alta **solo crea usuarios con rol `ROLE_LUTHIER`**: el rol no viaja en el `RequestDTO`. El primer `ROLE_ADMIN` lo crea el `DevDataInitializer` (E0-4).
* **Validación del correo:** obligatorio, con formato de correo válido y de 254 caracteres como máximo. Los mensajes van en castellano (ADR-004).
* **Normalización:** el correo se guarda sin espacios al principio ni al final y en minúsculas. La comprobación de existencia y el guardado usan ese mismo valor, así que `Dani@x.com` y `dani@x.com` son el mismo usuario.
* **Correo ya existente:** `409` con `ResourceAlreadyExistsException` y el mensaje «Ya existe un usuario con el correo electrónico indicado.»
* **Tests:** el test unitario del Service cubre la comprobación previa del correo (`existsByEmail`). La restricción `unique` de la base de datos solo se ejercita con un test de integración que guarde dos `AppUser` con el mismo correo saltándose el Service (por ejemplo, con `saveAndFlush`), y debe escribirse en esta issue.
* **Contraseña inicial:** la genera el sistema, de forma aleatoria con una fuente segura (`SecureRandom`) y de al menos 12 caracteres. Se guarda con BCrypt mediante el `PasswordEncoder`.
* La contraseña inicial se devuelve **una sola vez**, en la respuesta del alta, porque en la v1 no hay envío de correos. Ninguna otra respuesta la incluye.
* Respuesta de éxito: `201` con el `id`, el `email`, el `role` y la contraseña inicial.
* **Por decidir (E1-4):** hasta que se apliquen las restricciones por rol (E1-5, Sprint 2), cualquier usuario autenticado podría llamar al alta. Se decide en E1-4 si se adelanta un matcher que la limite a `ADMIN`.

## Login y JWT (E1-3)

Todo lo de esta sección es propuesta hasta que se abra E1-3.

* Endpoint público de login con `email` y `password`.
* Credenciales incorrectas: `401` con un mensaje genérico que no distingue entre correo inexistente y contraseña errónea.
* JWT sin estado, firmado con `JWT_SECRET` (variable de entorno, sin valor por defecto). Las fechas de emisión y caducidad usan un `Clock` inyectado.
* **Por decidir (E1-3):** el valor de la caducidad (corta y configurable) y qué identifica al usuario en el token (el correo o el `id`).

## Filtro y cadena de la API (E1-4)

Todo lo de esta sección es propuesta hasta que se abra E1-4.

* El token viaja en la cabecera `Authorization: Bearer <token>`.
* Cadena sin estado para `/api/**`, con CSRF desactivado.
* Token ausente, inválido o caducado: `401`. El cuerpo en JSON llega en E1-6 (Sprint 2).
* **Por decidir (E1-4):** qué rutas son públicas además del login (Swagger y la consola H2 en el perfil `dev`), y si el usuario autenticado se carga de la base de datos en cada petición o se toma de los datos del token.

## Casos límite

* Correo con mayúsculas o con espacios alrededor: se normaliza antes de comprobar si existe.
* Dos altas simultáneas con el mismo correo: manda la restricción de unicidad de la base de datos, y el `DataIntegrityViolationException` se devuelve como `409` con el mensaje genérico (ADR-006).
* La contraseña, también la inicial, no se escribe nunca en los logs.