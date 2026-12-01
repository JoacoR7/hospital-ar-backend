# Hospital AR Backend

API REST de Hospital AR construida con Java 21 y Spring Boot. Gestiona camas, pacientes, asignaciones, usuarios, auditoría y resolución segura de identificadores QR.

## Archivos e historia clínica

- `GET /api/v1/patients/{id}/clinical-history`: ficha clínica, entradas y metadatos de adjuntos.
- `POST /api/v1/patients/{id}/clinical-history/entries`: agrega una entrada con título, contenido, fecha y autor autenticado.
- `POST /api/v1/patients/{id}/documents`: multipart con `file`, `category` (`STUDY`, `CLINICAL_HISTORY`, `OTHER`) y `description` opcional.
- `GET /api/v1/patients/{id}/documents` y `GET /api/v1/patients/{id}/documents/{documentId}/content`: lista y consulta del archivo. `?download=true` solicita descarga.
- `GET /api/v1/patients/{id}/clinical-history.pdf`: exportación completa de los datos clínicos y las entradas en PDF, con índice de adjuntos. Los originales adjuntos se descargan por separado.

Los bytes se guardan en `patient_document.content` dentro de la base del servidor (`bytea` en PostgreSQL), junto con la asociación al paciente, categoría, tamaño, fecha y autor. No se guardan como una ruta a un archivo del servidor. Se admiten PDF, JPG, PNG y TXT UTF-8, hasta 10 MB. Las listas de adjuntos no cargan los binarios.

Ambos roles clínicos (`ROOT`, `MEDICO`) pueden consultar y agregar entradas/adjuntos. La API rechaza archivos bajo otro paciente o un paciente eliminado y audita las lecturas y cargas sin registrar el contenido clínico. La migración PostgreSQL es `V3__patient_documents_and_clinical_history.sql`; el perfil local actualiza su H2 persistente al iniciar.

## Ejecución local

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
