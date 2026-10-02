# Hospital AR Backend

API REST de Hospital AR construida con Java 21 y Spring Boot. Gestiona camas, pacientes, asignaciones, usuarios, auditoría y resolución segura de identificadores QR.

## Ejecución local simple

No requiere Docker, PostgreSQL ni Keycloak. Por defecto se activa el perfil `local`, que usa una base H2 persistente dentro de `data/`, un usuario ROOT local y datos ficticios de demostración.

```powershell
mvn spring-boot:run
```

Comprobar el servidor en `http://localhost:8080/actuator/health`. La cama demo es `BED-22` y su identificador QR es `demo-bed-22`.

Para volver al modo PostgreSQL + Keycloak, activar explícitamente el perfil `production` y configurar las variables de entorno correspondientes.

```powershell
mvn "-Dspring-boot.run.profiles=production" spring-boot:run
```

> Prototipo académico con datos ficticios. No usar con información clínica real.
