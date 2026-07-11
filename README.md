# Deber: Roles y Autorización con AWS Cognito (Estacionamiento)

Microservicio de estacionamiento con **autorización por roles** vía grupos de AWS Cognito.
Parte de la resolución de referencia del examen (autenticación básica) y agrega:

- Un **User Pool propio** en Cognito (`us-east-1`) con los grupos `ADMIN` y `USER`.
- Un `JwtAuthenticationConverter` que mapea el claim `cognito:groups` a authorities `ROLE_...`.
- Reglas de autorización en `SecurityConfig`: solo `ADMIN` crea espacios, solo `USER` registra
  entrada/salida.

## Stack

- Kotlin 2.2.21 + Spring Boot 4.0.6 + Gradle Kotlin DSL + Java 21
- PostgreSQL (vía `docker-compose`)
- Spring Security como OAuth2 Resource Server validando JWT de Cognito, con autorización por roles
- Arquitectura en capas: `controllers`, `services`, `repositories`, `entities`, `dto`, `mappers`, `exceptions`, `config`

## Dominio (dos tablas)

- `ParkingSpace`: código del puesto + estado (`occupied`).
- `Ticket`: placa, hora de entrada, hora de salida (nula mientras el auto sigue adentro) y el espacio asignado.

## Endpoints y rol requerido

| Método | Endpoint | Acceso | Rol requerido |
|---|---|---|---|
| `GET` | `/parking-spaces/available` | Público | ninguno |
| `POST` | `/parking-spaces` | Privado | `ADMIN` |
| `POST` | `/tickets/entry` | Privado | `USER` |
| `POST` | `/tickets/exit` | Privado | `USER` |

## Cómo correr

```bash
# 1) Base de datos
docker compose up -d

# 2) Configura el issuer-uri de TU PROPIO User Pool de Cognito en src/main/resources/application.yaml
#    (ver homework_roles.md, Parte 2, para crear el User Pool y los grupos ADMIN/USER)

# 3) App
./gradlew bootRun

# 4) Tests (service de dos repositorios con 100% de cobertura + tests de autorización por rol)
./gradlew test
```

## Notas

- `401` (sin token) y `403` (token válido sin el rol correcto) los genera Spring Security
  automáticamente; no se manejan en el `@RestControllerAdvice`.
- El backend no guarda usuarios ni roles en tabla: la identidad y los permisos vienen del JWT
  emitido por Cognito (claim `cognito:groups`).
- Ver `homework_roles.md` para la guía completa (incluida la creación manual del User Pool desde
  la consola de AWS) y `evidence/` para las capturas requeridas.