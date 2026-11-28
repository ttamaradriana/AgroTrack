# AgroTrack

Aplicación de gestión agrícola y ganadera compuesta por un cliente móvil nativo en **Android (Kotlin)** con enfoque *offline-first* (**Room**), un backend **REST en Spring Boot 3** y una base de datos relacional **PostgreSQL** (`agrotrack_db`).

## Arquitectura y tecnologías

- **Cliente móvil:** Android (Kotlin), persistencia local con Room/SQLite y comunicación REST en JSON mediante Retrofit + Gson.
- **Backend:** Spring Boot 3 (API REST).
- **Base de datos:** PostgreSQL (`agrotrack_db`).
- **Modo de trabajo:** *offline-first* para operar en campo sin cobertura continua y sincronizar con el servidor al recuperar conexión.

## Estructura del proyecto

- Backend en Spring Boot 3 (controladores, modelos, repositorios y configuración de base de datos).
- Aplicación Android en Kotlin (pantallas, almacenamiento local Room, repositorios de sincronización y cliente de red).

## Puesta en marcha en entorno local

1. **Base de datos:** crear y arrancar la base de datos `agrotrack_db` en PostgreSQL y revisar las credenciales en `application.properties` / `application.yml` (sin exponer contraseñas reales en el repositorio).
2. **Backend (Spring Boot):** iniciar el servidor Spring Boot (por defecto en el puerto `8080`, por ejemplo `http://192.168.1.90:8080` en red local durante pruebas).
3. **Aplicación Android:** abrir el proyecto en Android Studio, sincronizar Gradle y ejecutar en emulador o dispositivo conectado a la misma red local.

## Seguridad y alcance actual

- Validación de credenciales en `POST /api/usuarios/login` con hash SHA-256 y sin exponer el hash de contraseña en las respuestas (`@JsonProperty(access = JsonProperty.Access.WRITE_ONLY)` / DTO).
- Aislamiento de datos operativos por usuario y configuración de dirección de red orientada a pruebas locales (HTTPS/TLS y JWT contemplados como evolución para producción).
