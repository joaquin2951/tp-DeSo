# Capit@l Humano — Gestión de Evaluaciones de Perfiles (versión web)

Trabajo Práctico 2026 de **Desarrollo de Software** — UTN Facultad Regional Santa Fe — **Grupo 17**.

**Integrantes:** Hernández Joaquín, Leguizamón Matias, Perezlindo Joaquín, Pinget Gonzalo, Vianco Ariel.

Aplicación web para que los consultores de Capit@l Humano evalúen candidatos para los puestos de sus empresas
cliente. Los consultores administran puestos, competencias, factores, preguntas y opciones de respuesta, generan
cuestionarios para los candidatos y emiten reportes. Los candidatos ingresan con su documento y una clave para
completar el cuestionario.

Es el mismo sistema del TP de Diseño de Sistemas, implementado como aplicación cliente-servidor:

```
Navegador ──HTTP──► Frontend Next.js (puerto 3000)       descarga las páginas
    │
    └──HTTP/JSON + token JWT──► API REST Spring Boot (puerto 8080) ──JDBC──► PostgreSQL 16 en Docker (puerto 5432)
```

## Tecnologías

| Componente | Versión / detalle |
| --- | --- |
| Backend (`/api`) | Java 21, Spring Boot 4.1.1 (API REST), Spring Data JPA / Hibernate |
| Seguridad | Token JWT (jjwt 0.13) validado por un interceptor propio |
| Documentación de la API | springdoc-openapi (Swagger UI) |
| Excel | Apache POI 5.3.0 (exportación de claves de los candidatos) |
| Frontend (`/frontend`) | Next.js 16.4.6, React 19, TypeScript |
| Base de datos | PostgreSQL 16 en Docker |
| Otros | Lombok, Maven (wrapper incluido) |

## Requisitos

- **JDK 21**.
- **Node.js 20 o superior** (con npm).
- **Docker Desktop** (o Docker Engine con Docker Compose) para la base de datos.
- Maven no hace falta instalarlo: el backend trae el wrapper (`mvnw` / `mvnw.cmd`).

## Puesta en marcha

Se levantan tres cosas, en este orden: la base de datos, la API y el frontend. Cada una en su propia terminal.

1. **Base de datos**, desde la raíz del repositorio:

   ```bash
   docker compose --profile tools up -d
   ```

   Crea el contenedor `capitalhumano-db` (PostgreSQL en el puerto 5432, base `capitalhumano`, usuario y
   contraseña `capital`). Los datos quedan en un volumen de Docker y se conservan entre ejecuciones.

2. **API**, desde la carpeta `api`:

   ```bash
   ./mvnw spring-boot:run          # en Windows: mvnw.cmd spring-boot:run
   ```

   También se puede ejecutar la clase `com.prueba.pruebatp.PruebaTpApplication` desde IntelliJ IDEA.
   En la primera ejecución Hibernate crea las tablas y se cargan los datos de demostración (ver más abajo).
   La carga es idempotente: en las siguientes ejecuciones no se duplica nada.
   La API queda en http://localhost:8080.

3. **Frontend**, desde la carpeta `frontend`:

   ```bash
   cp .env.example .env.local      # en Windows: copy .env.example .env.local
   npm install
   npm run dev
   ```

   Abrir http://localhost:3000.

## Cómo ingresar

**Consultores.** La autenticación contra el LDAP de la empresa está simulada (`GestorLDAP`). Usuarios disponibles:

| Usuario | Contraseña |
| --- | --- |
| ADMIN | 123 |
| MGARCIA | 123 |
| RPEREZ | 123 |

**Candidatos.** Ingresan con tipo y número de documento y la clave que se genera al evaluarlos. Los datos de
demostración traen candidatos listos para probar el cuestionario (tipo de documento DNI en todos los casos):

| Candidato | Documento | Clave | Qué se ve al ingresar |
| --- | --- | --- | --- |
| 1011 Sosa | 29123456 | DEMO0011 | Cuestionario activo: se responde desde el principio |
| 1014 Álvarez | 42456789 | DEMO0014 | Cuestionario en proceso: retoma desde el bloque pendiente |
| 1018 Díaz | 34890123 | DEMO0018 | Se superó el límite de accesos |
| 1020 Pérez | 36012345 | DEMO0020 | Activo vencido: pasa a SIN CONTESTAR |
| 1021 Gómez | 37123123 | DEMO0021 | En proceso vencido: pasa a INCOMPLETO  |

Al iniciar sesión, la API devuelve un token JWT que el frontend guarda y manda en cada pedido. La sesión dura 8 horas
para el consultor y 2 horas para el candidato.

## Casos de uso implementados

| CU | Nombre | Dónde se accede |
| --- | --- | --- |
| CU001 | Autenticar usuario | Pantalla de ingreso (`/login`) |
| CU006 | Importar candidatos | Menú lateral → Importar candidatos |
| CU008 a CU011 | Gestionar, dar de alta, modificar y dar de baja puestos | Menú lateral → Puestos |
| CU012 a CU015 | Gestionar, dar de alta, modificar y dar de baja competencias | Menú lateral → Competencias |
| CU016 a CU019 | Gestionar, dar de alta, modificar y dar de baja factores | Menú lateral → Factores |
| CU020 a CU023 | Gestionar, dar de alta, modificar y dar de baja preguntas | Menú lateral → Preguntas |
| CU024, CU029 a CU031 | Gestionar, dar de alta, modificar y dar de baja opciones de respuesta | Menú lateral → Opciones de respuesta |
| CU025 | Evaluar a candidatos | Menú lateral → Evaluar candidatos |
| CU026 | Completar cuestionario | Ingreso como candidato (`/cuestionario`) |
| CU027 | Emitir reporte comparativo | Menú lateral → Reporte comparativo |
| CU028 | Emitir orden de mérito | Menú lateral → Orden de mérito |
| CU032 | Finalizar cuestionarios | Proceso automático |

No implementados: **CU007** (Exportar resultados) y **CU033** (Generar pregunta con IA).

## Datos de demostración

Al iniciar la API por primera vez se cargan:

- 3 consultores (ADMIN, MGARCIA y RPEREZ) y el usuario interno SISTEMA.
- 21 candidatos (números de candidato 1001 a 1021; el 1019 está dado de baja). Libres para probar el CU025:
  1001 a 1005 y 1017.
- 3 opciones de respuesta (escalas de acuerdo, de frecuencia y de nivel de dominio).
- 10 competencias con sus factores y preguntas. Las competencias 4 (Comunicación) y 10 (Atención al cliente) no
  son evaluables, para probar el MSG025_03.
- 8 puestos de 4 empresas. El 3 y el 6 no son evaluables y el 8 está dado de baja.
- Evaluaciones ya realizadas para los puestos 1 y 2, con cuestionarios en todos los estados (completos,
  incompletos, sin contestar, activos y en proceso). Sirven para probar el orden de mérito y el reporte comparativo
  sin tener que completar cuestionarios a mano.

Para no cargar estos datos, poner `app.seed.enabled=false` en `application.properties`.

## Archivos

La API no guarda archivos: los genera en memoria y los devuelve en la respuesta.

| Archivo | Cómo se obtiene |
| --- | --- |
| Claves de los candidatos evaluados, `aaaa-mm-dd-hh-mm-NombreFunción.xls` | Botón "Sí, descargar Excel" al finalizar la evaluación. Lo descarga el navegador |
| Reporte comparativo y orden de mérito | Botón "Imprimir". El reporte HTML se abre en una pestaña nueva con el diálogo de impresión (se puede imprimir o guardar como PDF) |
| Candidatos a importar | Se sube un archivo `.csv` desde el navegador (máximo 5 MB) |

Para probar el CU006 hay un archivo de ejemplo en `ejemplos/candidatos_ejemplo.csv`. Crea 3 candidatos, actualiza
el 1001, da de baja el 1002 e incluye 3 filas con errores para ver cómo se informan.


## API REST

Con la API levantada, la documentación interactiva está en **http://localhost:8080/swagger-ui.html**
(definición OpenAPI en http://localhost:8080/v3/api-docs). Para probar los endpoints protegidos:

1. Llamar a `POST /api/auth/consultor` con `{"usuario": "ADMIN", "contrasenia": "123"}`.
2. Copiar el `token` de la respuesta, presionar **Authorize** y pegarlo.

| Ruta base | Casos de uso |
| --- | --- |
| `/api/auth` | CU001 (consultor y candidato) |
| `/api/puestos`, `/api/competencias`, `/api/factores`, `/api/preguntas`, `/api/opciones-respuesta` | ABM de datos básicos (CU008 a CU024, CU029 a CU031) |
| `/api/candidatos` | CU006 |
| `/api/evaluaciones` | CU025 |
| `/api/cuestionario` | CU026 (con el token del candidato) |
| `/api/reportes/comparativo` | CU027 |
| `/api/orden-de-merito` | CU028 |

Cuando una regla de negocio no se cumple, la API responde 400, 404, 409 o 413. El cuerpo trae el código, el
mensaje del caso de uso (`mensaje`) y, si falló la validación de los datos de entrada, el error de cada campo
(`campos`). El frontend muestra esos mensajes en pantalla.

## Configuración

**API** — `api/src/main/resources/application.properties`. Los valores entre `${...}` se pueden cambiar con
variables de entorno.

| Propiedad | Para qué sirve | Valor por defecto |
| --- | --- | --- |
| `server.port` (`PORT`) | Puerto de la API | `8080` |
| `app.cors.origenes` (`CORS_ORIGENES`) | Orígenes que pueden llamar a la API desde el navegador, separados por coma | `http://localhost:3000` |
| `spring.datasource.url` / `username` / `password` (`DB_URL`, `DB_USER`, `DB_PASSWORD`) | Conexión a PostgreSQL | `jdbc:postgresql://localhost:5432/capitalhumano`, `capital`, `capital` |
| `app.jwt.secreto` (`JWT_SECRETO`) | Clave para firmar los tokens (al menos 32 caracteres) | Clave de desarrollo |
| `app.jwt.duracion-consultor-minutos` / `app.jwt.duracion-candidato-minutos` | Duración de la sesión | `480` / `120` |
| `app.seed.enabled` | Carga de los datos de demostración | `true` |
| `app.proceso.finalizar-cuestionarios.habilitado` | Activa el proceso automático del CU032 | `true` |
| `app.proceso.finalizar-cuestionarios.demora-inicial-ms` | Espera antes de la primera ejecución del CU032 | `15000` (15 segundos) |
| `app.proceso.finalizar-cuestionarios.intervalo-ms` | Frecuencia del CU032 | `300000` (5 minutos) |

El proceso del CU032 pasa a INCOMPLETO los cuestionarios en proceso que superaron el tiempo máximo y a SIN CONTESTAR
los activos que superaron el tiempo máximo sin iniciarse. Cada ejecución queda registrada en la tabla
`REGISTRO_EJECUCION_PROCESO`.

Los candidatos 1020 y 1021 tienen cuestionarios ya vencidos, pensados para mostrar cómo el CU026 los vence cuando el
candidato intenta ingresar. Con el CU032 habilitado, el proceso los finaliza a los 15 segundos de iniciar la API.
Para mostrar ese caso del CU026, poner `app.proceso.finalizar-cuestionarios.habilitado=false`.

**Frontend** — `frontend/.env.local` (se copia de `.env.example`).

| Variable | Para qué sirve | Valor por defecto |
| --- | --- | --- |
| `NEXT_PUBLIC_API_URL` | URL de la API, sin barra al final | `http://localhost:8080` |

## Base de datos

- **Ver las tablas:** `docker compose --profile tools up -d` levanta Adminer en http://localhost:8081
  (sistema: PostgreSQL, servidor: `db`, usuario y contraseña: `capital`, base: `capitalhumano`).
  La auditoría de altas, modificaciones y bajas está en `REGISTRO_AUDITORIA`.
- **Apagar la base:** `docker compose down` (conserva los datos).
- **Empezar de cero:** `docker compose --profile tools down -v` borra el volumen; en la siguiente ejecución de la API se vuelven a
  crear las tablas y los datos de demostración.

## Compilar y probar

**API**, desde `api`:

```bash
./mvnw clean package              # compila, corre los tests y arma el .jar en target/
./mvnw test                       # solo los tests
```

`PruebaTpApplicationTests` levanta el contexto completo de Spring y se conecta a PostgreSQL, así que la base tiene
que estar levantada. Los tests de los gestores usan Mockito y no la necesitan. Para compilar sin correr los tests:
`./mvnw clean package -DskipTests`.

**Frontend**, desde `frontend`:

```bash
npm run lint
npm run build                     # build de producción. Después se puede servir con npm run start
```

## Estructura del proyecto

```
tp-DeSo/
├── api/                    Backend Spring Boot
│   └── src/main/java/com/prueba/pruebatp/
│       ├── controller/     Controllers REST (boundaries), Descargas y manejador global de excepciones
│       ├── seguridad/      Token JWT e interceptor de autenticación
│       ├── services/       Gestores (control): lógica de cada caso de uso, con sus transacciones
│       ├── DAO/            Interfaces de acceso a datos (Spring Data JPA)
│       ├── DTO/            Objetos de transferencia; en DTO/request, los cuerpos de los pedidos
│       ├── domain/         Entidades JPA, estados del cuestionario, reportes y adaptadores (Excel)
│       ├── enums/          Estados y tipos (EstadoCuestionario, TipoCompetencia, ...)
│       ├── exception/      Excepciones de negocio
│       └── config/         Datos de demostración, CORS, Swagger y planificador de procesos (CU032)
├── frontend/               Frontend Next.js (ver frontend/README.md)
│   └── src/
│       ├── app/            Páginas: login/, consultor/ y cuestionario/
│       ├── componentes/    Piezas reutilizables de la interfaz
│       ├── servicios/      Una función por endpoint de la API
│       ├── lib/            Cliente de la API, sesión y rutas
│       └── tipos/          Tipos TypeScript que copian los DTO del backend
├── docs/                   Diagramas (clases, despliegue, secuencia, ER) y documento de decisiones de diseño
├── ejemplos/               Archivo CSV de ejemplo para el CU006
└── docker-compose.yml      PostgreSQL y Adminer
```

El backend sigue el patrón BCE (Boundary – Control – Entity) con DAO y DTO: los controllers solo hablan con su
gestor, los gestores con los DAO y las entidades, y entre capas viajan DTO. Además se usan los patrones State
(estados del cuestionario), Template Method (reportes HTML), Strategy (`Reportable`) y Adapter (`Exportable` /
`AdaptadorExcel`). Las decisiones de diseño que tomamos y que se apartan del enunciado están en `docs/Decisiones/Decisiones de diseño.pdf`.
