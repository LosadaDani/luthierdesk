# Reglas de dominio

Índice de los documentos de reglas de negocio de LuthierDesk. Cada documento recoge las reglas, los estados y los casos límite de un Epic. **Antes de trabajar en una issue, abre el documento que le corresponda.**

El flujo de negocio central y el modelo de dominio inicial están en `PROJECT_OVERVIEW.md`.

## Documentos

| Documento | Qué recoge | Cuándo leerlo |
|---|---|---|
| [`DOMAIN_SEGURIDAD.md`](DOMAIN_SEGURIDAD.md) | Usuarios, roles, alta de usuarios, login y JWT de la API | Cualquier issue del Epic E1 (seguridad) |

## Convención

* Un documento `DOMAIN_<tema>.md` por cada Epic con reglas de negocio propias.
* Se escribe antes de codificar el Epic y se añade a la tabla de arriba.
* Estructura: **Reglas**, **Estados y transiciones** (si los hay), **Casos límite** y **Decisiones**.