# Hospital AR Backend

API REST de Hospital AR construida con Java 21 y Spring Boot. Gestiona camas, pacientes, asignaciones, usuarios, auditoría y resolución segura de identificadores QR.

## Arquitectura

Capas con una base genérica en cada una, sobre `com.hospitalar.backend`:

- `business/domain/entity` y `business/domain/enumeration`: entidades JPA (Lombok) que extienden `BaseEntity` (UUID, versión, fechas y `eliminado`). La baja es lógica.
- `business/logic/dto` y `dto/adapter`: un DTO por archivo, clases terminadas en `DTO` (sin `record`). El mapeo es manual en adapters que extienden `BaseAdapter`.
- `business/persistence/repository`: interfaces que extienden `BaseRepository`. Cada repositorio devuelve sólo su entidad o proyecciones de ella.
- `business/logic/service`: servicios que extienden `BaseService` (`alta`, `modificar`, `baja`, `obtener`, `listar`) y se personalizan con los hooks `validar`, `preAlta`, `postAlta`, `preModificacion`, `postModificacion`, `preBaja` y `postBaja`. Cada servicio usa sólo su propio repositorio; para otra entidad inyecta su servicio y usa `buscarEntidad(id)`. Las operaciones que cruzan entidades están en `*FacadeService` y `QrScanService`. No hay dependencias circulares entre servicios. Los errores de negocio son `ErrorServiceException`, con estado HTTP y código.
- `controller/rest`: controllers `*RestController`. Los CRUD extienden `BaseRestController`. `ErrorServiceExceptionHandler` arma todas las respuestas de error.
- `security`: la autorización por rol se define por URL en `ReglasAutorizacion`, compartida por ambos perfiles (no se usa `@PreAuthorize`). Un endpoint nuevo necesita su regla, porque lo que no figura se rechaza.

No se usa `var`: cada variable declara su tipo.

## Archivos e historia clínica

- `GET /api/v1/patients/{id}/clinical-history`: ficha clínica, entradas y metadatos de adjuntos.
- `POST /api/v1/patients/{id}/clinical-history/entries`: agrega una entrada con título, contenido, fecha y autor autenticado.
- `POST /api/v1/patients/{id}/documents`: multipart con `file`, `category` (`STUDY`, `CLINICAL_HISTORY`, `OTHER`) y `description` opcional.
- `GET /api/v1/patients/{id}/documents` y `GET /api/v1/patients/{id}/documents/{documentId}/content`: lista y consulta del archivo. `?download=true` solicita descarga.
- `GET /api/v1/patients/{id}/clinical-history.pdf`: exportación completa de los datos clínicos y las entradas en PDF, con índice de adjuntos. Los originales adjuntos se descargan por separado.

Los bytes se guardan en `patient_document.content` dentro de la base del servidor (`bytea` en PostgreSQL), junto con la asociación al paciente, categoría, tamaño, fecha y autor. No se guardan como una ruta a un archivo del servidor. Se admiten PDF, JPG, PNG y TXT UTF-8, hasta 10 MB. Las listas de adjuntos no cargan los binarios.

`ROOT` y `MEDICO` consultan y agregan entradas y adjuntos, y exportan el PDF. `ENFERMERO` sólo lee y escribe notas de enfermería y ve los archivos de categoría `OTHER`. La API rechaza archivos bajo otro paciente o un paciente eliminado y audita las lecturas y cargas sin registrar el contenido clínico. La migración PostgreSQL es `V3__patient_documents_and_clinical_history.sql`; el perfil local actualiza su H2 persistente al iniciar.

## Ejecución local

No requiere Docker, PostgreSQL ni Keycloak. Por defecto se activa el perfil `local`, que usa una base H2 persistente dentro de `data/`, usuarios de prueba con contraseña y datos ficticios de demostración.

```powershell
mvn spring-boot:run
```

Comprobar el servidor en `http://localhost:8080/actuator/health`.

### Usuarios y perfiles

En el perfil `local` el backend tiene su propio login (`POST /api/v1/auth/login`) y firma tokens válidos por 8 horas. La clave se genera en cada arranque, así que **reiniciar el backend cierra todas las sesiones**. Es sólo para la demo en una red privada; en `production` la identidad la maneja Keycloak y esa ruta no existe.

| Usuario | Contraseña | Perfil | Web | App móvil |
|---|---|---|---|---|
| `root.demo` | `RootDemo-2026!` | Administrador (`ROOT`) | Sí | No |
| `medico.rivas`, `medico.molina`, `medico.sosa` | `MedicoDemo-2026!` | Médico | Sí | Sí |
| `enfermero.luna` | `EnfermeroDemo-2026!` | Enfermero | Sí | Sí |

Los usuarios que falten se crean en cada arranque; los existentes no se modifican. Los que crea ROOT desde el panel usan la contraseña inicial cargada ahí.

| | Médico | Enfermero |
|---|---|---|
| Datos del paciente, cama y motivo | Ve | Ve |
| Patologías y alergias, tratamiento, indicaciones, evolución | Ve y edita | Ve |
| Signos vitales | Ve y edita | Ve y edita (`PUT /patients/{id}/vital-signs`) |
| Estudios positivos, laboratorios, ECG | Ve y edita | No ve |
| Historia clínica | Ve todo y escribe | Ve y escribe sólo notas de enfermería |
| Exportar PDF, adjuntar archivos, asignar camas | Sí | No |
| Usuarios, auditoría, rotar QR | No (sólo ROOT) | No |

El filtrado se hace en el backend: para enfermería `positiveStudies` no viaja en el JSON y los archivos de otras categorías responden 403.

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

Una base creada antes de agregar el perfil Enfermero no admite el rol nuevo en H2; hay que recrearla de esta forma.

Para volver al modo PostgreSQL + Keycloak, activar explícitamente el perfil `production` y configurar las variables de entorno correspondientes.

```powershell
mvn "-Dspring-boot.run.profiles=production" spring-boot:run
```

La migración `V4__nursing_role.sql` agrega `ENFERMERO` y el tipo de entrada de historia clínica.

> Prototipo académico con datos ficticios. No usar con información clínica real.
