# Plataforma de Gestión Académica y Registro de Calificaciones — Grupo 2

Proyecto de la asignatura Validación y Verificación de Software (UDLA). Es una aplicación **OpenXava**
generada a partir del diseño del sistema: el diagrama de clases (Fig. 4) y el diagrama ER (Fig. 5) del
documento de arquitectura del Grupo 2, y las reglas de la ERS (RF y RV-01…RV-09).

**Fase 1 — Implementación de clases:** las 12 clases del diagrama están implementadas como entidades
JPA. OpenXava genera a partir de ellas las pantallas de gestión (lista y formulario) de cada una.

Integrantes: _(completar)_

## Tecnologías

| Componente | Versión |
|---|---|
| OpenXava | 8.0.2 (Spring Boot 4.1, Jakarta EE 11, Hibernate 7.4, Hibernate Validator 9.1) |
| Java | 21 |
| Maven | 3.9 |
| Base de datos de desarrollo | HSQLDB 2.7 embebida (PostgreSQL 16 previsto para producción) |
| IDE | IntelliJ IDEA |

## Cómo ejecutarlo

1. Requisitos: JDK 21 y Maven. Si en la terminal `java -version` no muestra 21, apuntar `JAVA_HOME` al
   JDK 21 antes de usar Maven, por ejemplo en Git Bash:
   `export JAVA_HOME="/c/Program Files/Java/jdk-21"`.
2. Compilar: `mvn -q compile`.
3. Ejecutar la clase `com.unidevs.gestionacademica.GestionacademicaApplication` desde IntelliJ, o
   `mvn spring-boot:run`.
4. Abrir `http://localhost:8080/gestionacademica` e ingresar con `admin` / `admin`.

Las tablas se crean solas en la carpeta `data/`, que no se sube a Git: cada integrante tiene su propia base
de datos. Si se renombra o elimina un campo de una entidad, borrar `data/` y volver a ejecutar.

## Clases implementadas

Paquete `com.unidevs.gestionacademica.model`. Cada clase tiene su módulo en el menú.

| Clase | Tabla | Relaciones | Reglas principales |
|---|---|---|---|
| PeriodoLectivo | `periodo_lectivo` | 1–* Paralelo, 1–* Bitacora | Nace ABIERTO; fin > inicio; límite de notas ≥ fin (RF 2.1); umbral 1–100, 70 por defecto |
| Asignatura | `asignatura` | 1–* ComponenteEvaluacion | Código RV-05; horas 1–300 (RF 2.3) |
| ComponenteEvaluacion | `componente_evaluacion` | *–1 Asignatura | Ponderación 0.01–100.00 |
| Malla | `malla`, `malla_asignatura` | *–* Asignatura, 1–* Estudiante | Asignatura no repetida (PK compuesta) |
| Docente | `docente` | 1–* Paralelo | Cédula RV-02 única y no modificable (RF 3.4); nombres RV-04; correo RV-03 |
| Estudiante | `estudiante` | *–1 Malla, 1–* Matricula | Como Docente; la malla debe tener asignaturas (RF 3.2) |
| Usuario | `usuario` | *–0..1 Docente / Estudiante | Contraseña RV-08, solo se guarda el hash; perfil coherente con el rol |
| Paralelo | `paralelo` | *–1 PeriodoLectivo, Asignatura, Docente; 1–* Matricula | Código RV-05; cupo 1–100 (RF 4.1); único por período y asignatura; solo en períodos abiertos (CU-04); calculados matriculados y cupos disponibles |
| Matricula | `matricula` | *–1 Estudiante, Paralelo; 1–* Asistencia, Calificacion | Estudiante activo y asignatura de su malla (RF 5.1); una por asignatura y período (RF 5.3); calculados promedio (RF 7.3) y % de asistencia (RF 6.4) |
| Asistencia | `asistencia` | *–1 Matricula | Fecha no futura y dentro del período (RV-06, RF 6.1); una por fecha |
| Calificacion | `calificacion` | *–1 Matricula, ComponenteEvaluacion | Nota 0.00–10.00 con 2 decimales, vacía = sin nota (RV-07, RF 7.1); una por componente |
| Bitacora | `bitacora` | *–1 Usuario, PeriodoLectivo; *–0..1 Calificacion, Bitacora (autorización) | Motivo ≥ 10 caracteres (RF 7.4); reglas por tipo de evento (RF 7.5, RF 10); solo lectura una vez creada |

Enums: `Rol`, `EstadoPeriodo`, `EstadoMatricula`, `EstadoAsistencia`, `TipoEvento`. Validador de cédula
ecuatoriana en `com.unidevs.gestionacademica.validadores.Cedula`.

Con el período CERRADO no se pueden modificar paralelos, notas ni asistencias (CU-04, RF 6.3, RF 7.2).

## Pendiente para fases posteriores

- Control de cupo con bloqueo transaccional (RF 5.2) y matrícula atómica de varios paralelos (RF 5.4).
- Ponderaciones que sumen 100 (RF 2.5) y fecha límite de notas con autorización del administrador
  (RF 7.2, RF 7.5).
- Acciones de cerrar período y rectificar nota que generen la bitácora automáticamente; impedir borrar
  registros de la bitácora.
- Mensajes propios para duplicados (cédula, paralelo, matrícula) en lugar del genérico de OpenXava.
- Inicio de sesión con las cuentas de `Usuario` y permisos por rol (hoy se ingresa con `admin`).
- PostgreSQL 16 y hash de contraseñas con BCrypt.
