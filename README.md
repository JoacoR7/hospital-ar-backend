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

Comprobar el servidor en `http://localhost:8080/actuator/health`.

### Datos iniciales

Si la base está vacía, `LocalDataInitializer` carga 10 camas, 8 pacientes ficticios, asignaciones, historia clínica y archivos adjuntos. Si ya hay camas o pacientes no modifica nada, por lo que los cambios se conservan entre reinicios.

| Cama | Contenido del QR | Estado inicial |
|---|---|---|
| `BED-22` | `hospitalar://bed/demo-bed-22` | Ana Pérez |
| `BED-23` | `hospitalar://bed/demo-bed-23` | Martín Gómez |
| `BED-24` | `hospitalar://bed/demo-bed-24` | Disponible, con una internación finalizada |
| `BED-101` | `hospitalar://bed/demo-bed-101` | Roberto Díaz |
| `BED-102` | `hospitalar://bed/demo-bed-102` | Elena Torres |
| `BED-103` | `hospitalar://bed/demo-bed-103` | Disponible |
| `BED-201` | `hospitalar://bed/demo-bed-201` | Lucía Fernández |
| `BED-202` | `hospitalar://bed/demo-bed-202` | Fuera de servicio |
| `BED-301` | `hospitalar://bed/demo-bed-301` | Joaquín Ruiz |
| `BED-302` | `hospitalar://bed/demo-bed-302` | Deshabilitada (el QR responde 404) |

Sofía Herrera y Tomás Acosta quedan sin cama para asignarlos en vivo. Los QR son fijos y sólo existen en el perfil `local`: se pueden imprimir una vez y siguen sirviendo aunque se recree la base, salvo que se roten desde el panel.

Para volver a los datos iniciales, detener el backend, borrar la base y arrancar con `clean` (evita clases de versiones anteriores en `target/`):

```powershell
Remove-Item data/hospitalar.mv.db
mvn clean spring-boot:run
```

Para volver al modo PostgreSQL + Keycloak, activar explícitamente el perfil `production` y configurar las variables de entorno correspondientes.

```powershell
mvn "-Dspring-boot.run.profiles=production" spring-boot:run
```

> Prototipo académico con datos ficticios. No usar con información clínica real.
