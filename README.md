# Hospital AR — Backend

Este README presenta el sistema completo y describe el servidor. Los detalles de la app móvil y del panel web están en sus propios repositorios.

## ¿Qué es Hospital AR?

Hospital AR permite consultar la información de un paciente internado usando **realidad aumentada**. Cada cama del hospital tiene pegado un código QR. Un médico o enfermero apunta la cámara del celular a ese código y la aplicación muestra, **flotando sobre el QR en el espacio real**, una tarjeta 3D con los datos del paciente que ocupa esa cama: motivo de internación, alergias, signos vitales, tratamiento, estudios, etc.

El sistema tiene tres piezas principales:

```
   Cama con QR                Celular (app RA)                 Servidor (este repo)
  ┌───────────┐   cámara    ┌──────────────────┐   HTTPS      ┌────────────────────┐
  │  ▓▓ ▓ ▓▓  │ ──────────▶ │ ARCore detecta y │ ───────────▶ │ Valida el usuario, │
  │  ▓ ▓▓ ▓▓  │             │ sigue el QR,     │  "escaneé    │ resuelve la cama y │
  │  ▓▓ ▓ ▓▓  │             │ dibuja la tarjeta│   este QR"   │ devuelve los datos │
  └───────────┘             │ 3D encima        │ ◀─────────── │ que puede ver      │
                            └──────────────────┘    ficha     └────────────────────┘
                                                                        ▲
                                              Panel web (administración)│
                                     carga pacientes, asigna camas, ────┘
                                     imprime los QR, gestiona usuarios
```

- **App móvil de RA** ([`hospital-ar-android`](https://github.com/JoacoR7/hospital-ar-android)): se encarga de la parte de realidad aumentada. Lee el QR, estima su posición y orientación en el espacio y ancla la tarjeta virtual sobre él.
- **Panel web** ([`hospital-ar-admin`](https://github.com/JoacoR7/hospital-ar-admin)): lo usa el personal para cargar pacientes, asignar camas, escribir la historia clínica e imprimir los códigos QR.
- **Backend** (este repositorio): es el "cerebro" detrás de ambos. Guarda los datos, decide quién puede ver qué y responde a la pregunta *"¿qué paciente está en la cama de este QR?"*.

## El rol del backend en la experiencia de RA

La aplicación de realidad aumentada no guarda datos clínicos. Su trabajo es **ver** el mundo real y **dibujar** contenido virtual sobre él. El contenido lo provee el backend. Cuando la cámara reconoce un QR ocurre lo siguiente:

1. La app envía al servidor el texto leído del QR, junto con la identidad del usuario que inició sesión.
2. El backend verifica que el usuario esté autorizado y que no esté haciendo demasiados escaneos seguidos.
3. Busca a qué cama corresponde ese código y si hay un paciente internado en ella.
4. Arma una respuesta **filtrada según el perfil** del usuario. Por ejemplo, un enfermero no recibe los estudios médicos.
5. Registra el escaneo en una auditoría (quién, cuándo y qué cama, sin copiar los datos clínicos).
6. La app recibe la ficha y la presenta como una tarjeta 3D anclada al QR.

Así, la tarjeta virtual siempre refleja el estado actual del hospital. Si un paciente cambia de cama o se actualizan sus signos vitales, el próximo escaneo ya muestra la información nueva sin tocar el código impreso.

### El QR como marcador y como llave

En este proyecto el código QR cumple dos funciones:

- **Marcador visual para la RA.** El backend genera las imágenes de los QR (PNG o SVG) siempre con las mismas proporciones y márgenes. La app móvil usa esa geometría conocida para calcular la posición del código en el espacio y ubicar la tarjeta sobre él; el proceso está explicado en su README.
- **Llave de acceso.** El QR **no contiene datos del paciente ni el número de cama**. Sólo tiene un identificador aleatorio y opaco, por ejemplo `hospitalar://bed/Xk3…`, generado con 32 bytes aleatorios. Si alguien fotografía el código no obtiene ninguna información; sólo un usuario autenticado puede canjearlo en el servidor. Si se sospecha que un QR se filtró, el administrador puede **rotarlo**: se genera un identificador nuevo y el código viejo deja de funcionar.

## Perfiles de usuario

El backend aplica la regla de "mínimo privilegio": cada perfil recibe sólo la información que necesita. El filtrado ocurre en el servidor, así que la app y el panel sólo reciben lo que el perfil puede ver.

| Perfil | Qué puede hacer |
|---|---|
| **Administrador** (`ROOT`) | Gestiona usuarios, camas y códigos QR, y consulta la auditoría. También puede hacer todo lo que hace un médico. Trabaja desde el panel web, no desde la app de RA. |
| **Médico** | Ve la ficha completa, edita los datos clínicos, escribe en la historia clínica, adjunta estudios y exporta la historia en PDF. |
| **Enfermero** | Ve los datos generales del paciente, registra signos vitales y notas de enfermería y consulta los archivos generales. No ve estudios, notas médicas ni asignaciones, y no exporta el PDF. |

## Qué información maneja

- **Camas**, cada una con su código QR y su estado (disponible, ocupada, fuera de servicio o deshabilitada).
- **Pacientes** con sus datos clínicos: patologías, alergias, tratamiento, indicaciones, evolución, signos vitales, laboratorios y estudios.
- **Asignaciones** que indican qué paciente ocupa qué cama y desde cuándo. Este vínculo es el que el QR resuelve.
- **Historia clínica** con entradas fechadas y firmadas por su autor, y **archivos adjuntos** (PDF, imágenes o texto) guardados en la base de datos.
- **Usuarios** y una **auditoría** de las acciones importantes.

Nada se borra físicamente: los registros eliminados se marcan como tales y se conservan, como corresponde a un sistema de salud.

## Cómo está construido

El backend es una **API REST** escrita en **Java 21** con **Spring Boot**. Está organizado en capas, cada una con una responsabilidad:

| Capa | Responsabilidad |
|---|---|
| Controladores (`controller`) | Reciben los pedidos HTTP de la app y del panel, y devuelven las respuestas en JSON. |
| Servicios (`business/logic`) | Contienen las reglas del negocio: asignar camas, resolver un QR, filtrar datos según el perfil, generar el PDF. |
| Persistencia (`business/persistence`) | Lee y escribe en la base de datos. |
| Dominio (`business/domain`) | Define las entidades del sistema: cama, paciente, asignación, usuario, etc. |
| Seguridad (`security`) | Autentica a los usuarios y define qué perfil puede acceder a cada operación. |

Puede funcionar de dos maneras:

- **Modo local:** no necesita instalar nada más que Java y Maven. Usa una base de datos embebida (H2), tiene su propio inicio de sesión con usuario y contraseña y carga un conjunto inicial de camas y pacientes. Es el modo indicado para desarrollo y demostraciones.
- **Modo producción:** usa PostgreSQL como base de datos y delega el inicio de sesión en **Keycloak**, un servidor de identidad estándar (OpenID Connect). Es el modo de despliegue en un entorno hospitalario.

## Ejecución local

Requisitos: Java 21 y Maven. Desde esta carpeta:

```powershell
mvn spring-boot:run
```

El servidor queda disponible en `http://localhost:8080` (se puede comprobar en `http://localhost:8080/actuator/health`). Para usarlo desde el celular, el teléfono y la PC deben estar en la misma red.

### Usuarios de prueba

Sirven tanto para el panel web como para la app móvil.

| Usuario | Contraseña | Perfil |
|---|---|---|
| `root.demo` | `RootDemo-2026!` | Administrador (sólo panel web) |
| `medico.rivas`, `medico.molina`, `medico.sosa` | `MedicoDemo-2026!` | Médico |
| `enfermero.luna` | `EnfermeroDemo-2026!` | Enfermero |

Al reiniciar el backend se cierran todas las sesiones y hay que volver a ingresar.

### Datos iniciales

La primera vez que arranca, el backend carga 10 camas y 8 pacientes. En modo local los QR son fijos, así que se pueden imprimir una vez (desde el panel web) y reutilizar.

| Cama | Estado inicial |
|---|---|
| `BED-22` | Ana Pérez |
| `BED-23` | Martín Gómez |
| `BED-24` | Disponible |
| `BED-101` | Roberto Díaz |
| `BED-102` | Elena Torres |
| `BED-103` | Disponible |
| `BED-201` | Lucía Fernández |
| `BED-202` | Fuera de servicio |
| `BED-301` | Joaquín Ruiz |
| `BED-302` | Deshabilitada (el QR no responde) |

Sofía Herrera y Tomás Acosta quedan sin cama para mostrar una asignación en vivo: al asignarlos desde el panel, el próximo escaneo del QR ya muestra al paciente nuevo.

Los cambios se conservan entre reinicios. Para volver a los datos iniciales, detener el backend y ejecutar:

```powershell
Remove-Item data/hospitalar.mv.db
mvn clean spring-boot:run
```

### Pruebas automáticas

```powershell
mvn test
```

## Documentación de cada componente

- [`hospital-ar-android`](https://github.com/JoacoR7/hospital-ar-android): cómo funciona la realidad aumentada, instalación y uso de la app.
- [`hospital-ar-admin`](https://github.com/JoacoR7/hospital-ar-admin): secciones del panel web y cómo ejecutarlo.
