# Capit@l Humano — Gestión de Evaluaciones de Perfiles

Trabajo Práctico 2026 de **Diseño de Sistemas de Información** — UTN Facultad Regional Santa Fe — **Grupo 17**.

Aplicación de escritorio para que los consultores de Capit@l Humano evalúen candidatos para los puestos de sus
empresas cliente. Los consultores administran puestos, competencias, factores, preguntas y opciones de respuesta,
generan cuestionarios para los candidatos y emiten reportes. Los candidatos ingresan con su documento y una clave
para completar el cuestionario.

## Tecnologías

| Componente | Versión / detalle |
| --- | --- |
| Java | 21 |
| Interfaz | JavaFX 21 (FXML + CSS) |
| Backend | Spring Boot 4.1.1 (inyección de dependencias y transacciones), sin servidor web |
| Persistencia | Spring Data JPA / Hibernate |
| Base de datos | PostgreSQL 16 en Docker |
| Excel | Apache POI 5.3.0 (exportación de claves de los candidatos) |
| Otros | Lombok, Maven (wrapper incluido) |

## Requisitos

- **JDK 21**.
- **Docker Desktop** (o Docker Engine con Docker Compose) para la base de datos.
- Maven no hace falta instalarlo: el proyecto trae el wrapper (`mvnw` / `mvnw.cmd`).

## Puesta en marcha

1. **Levantar la base de datos** desde la carpeta del proyecto:

   ```bash
   docker compose up -d
   ```

   Crea el contenedor `capitalhumano-db` (PostgreSQL en el puerto 5432, base `capitalhumano`, usuario y
   contraseña `capital`). Los datos quedan en un volumen de Docker y se conservan entre ejecuciones.

2. **Ejecutar la aplicación**, de una de estas formas:
   - Desde IntelliJ IDEA: ejecutar la clase `com.prueba.pruebatp.Main`.
   - Desde la terminal: `./mvnw javafx:run` (en Windows: `mvnw.cmd javafx:run`).

3. **Primera ejecución.** Hibernate crea las tablas automáticamente y se cargan los datos de demostración
   (ver más abajo). La carga es idempotente: en las siguientes ejecuciones no se duplica nada.

## Cómo ingresar

**Consultores.** La autenticación contra el LDAP de la empresa está simulada. Usuarios disponibles:

| Usuario | Contraseña |
| --- | --- |
| ADMIN | 123 |
| MGARCIA | 123 |
| RPEREZ | 123 |

**Candidatos.** Ingresan con tipo y número de documento y la clave que se genera al evaluarlos (CU025). Las claves
se muestran en pantalla y se pueden exportar a un archivo Excel. Para probar el cuestionario, lo más simple es
evaluar a un candidato con el usuario ADMIN y usar la clave generada.

Los datos que se ingresan por teclado se convierten siempre a mayúsculas, y la tecla Enter sobre un botón tiene el
mismo efecto que el clic.

## Casos de uso implementados

| CU | Nombre | Dónde se accede |
| --- | --- | --- |
| CU001 | Autenticar usuario | Pantalla de ingreso |
| CU006 | Importar candidatos | Panel principal → Importar candidatos |
| CU008 a CU011 | Gestionar, dar de alta, modificar y dar de baja puestos | Menú lateral → Puestos |
| CU012 a CU015 | Gestionar, dar de alta, modificar y dar de baja competencias | Menú lateral → Competencias |
| CU016 a CU019 | Gestionar, dar de alta, modificar y dar de baja factores | Menú lateral → Factores |
| CU020 a CU023 | Gestionar, dar de alta, modificar y dar de baja preguntas | Menú lateral → Preguntas |
| CU024, CU029 a CU031 | Gestionar, dar de alta, modificar y dar de baja opciones de respuesta | Menú lateral → Opciones resp. |
| CU025 | Evaluar a candidato | Panel principal → Evaluar candidatos |
| CU026 | Completar cuestionario | Ingreso como candidato |
| CU027 | Emitir reporte comparativo | Panel principal → Reporte comparativo |
| CU028 | Emitir orden de mérito | Panel principal → Orden de mérito |
| CU032 | Finalizar cuestionarios | Proceso automático (ver Configuración) |

No implementados: **CU007** (Exportar resultados) y **CU033** (Generar pregunta con IA; el botón "Generar con IA"
del alta de preguntas muestra un aviso).

## Datos de demostración

Al iniciar por primera vez se cargan:

- 3 consultores (ADMIN, MGARCIA y RPEREZ) y el usuario interno SISTEMA.
- 21 candidatos (números de candidato 1001 a 1021; el 1019 está dado de baja).
- 3 opciones de respuesta (escalas de acuerdo, de frecuencia y de nivel de dominio).
- 9 competencias con sus factores y preguntas, y 8 puestos de 4 empresas (uno dado de baja).
- Evaluaciones ya realizadas para los puestos 1 y 2, con cuestionarios en todos los estados (completos,
  incompletos, sin contestar, activos y en proceso). Sirven para probar el orden de mérito y el reporte comparativo
  sin tener que completar cuestionarios a mano.

Para no cargar estos datos, poner `app.seed.enabled=false` en `application.properties`.

## Archivos que genera la aplicación

| Archivo | Dónde queda |
| --- | --- |
| Claves de los candidatos evaluados (CU025), `aaaa-mm-dd-hh-mm-NombreFunción.xls` | En la carpeta que elija el consultor |
| Orden de mérito (CU028) y reporte comparativo (CU027) | `CapitalHumano-Reportes` dentro de la carpeta del usuario. Se abren en el navegador con el diálogo de impresión (se pueden imprimir o guardar como PDF) |

Para probar el CU006 hay un archivo de ejemplo en `ejemplos/candidatos_ejemplo.csv`. Crea 3 candidatos, actualiza
el 1001, da de baja el 1002 e incluye 3 filas con errores para ver cómo se informan.

## Configuración

Todo se configura en `src/main/resources/application.properties`.

| Propiedad | Para qué sirve | Valor por defecto |
| --- | --- | --- |
| `spring.datasource.url` / `username` / `password` | Conexión a PostgreSQL. También se pueden definir con las variables de entorno `DB_URL`, `DB_USER` y `DB_PASSWORD` | `jdbc:postgresql://localhost:5432/capitalhumano`, `capital`, `capital` |
| `app.seed.enabled` | Carga de los datos de demostración | `true` |
| `app.proceso.finalizar-cuestionarios.habilitado` | Activa el proceso automático del CU032 | `true` |
| `app.proceso.finalizar-cuestionarios.demora-inicial-ms` | Espera antes de la primera ejecución del CU032 | `15000` (15 segundos) |
| `app.proceso.finalizar-cuestionarios.intervalo-ms` | Frecuencia del CU032 | `300000` (5 minutos) |

El proceso del CU032 pasa a INCOMPLETO los cuestionarios en proceso que superaron el tiempo máximo y a SIN CONTESTAR
los activos que superaron el tiempo máximo sin iniciarse. Cada ejecución queda registrada, con fecha, hora, inicio
y fin, en la tabla `REGISTRO_EJECUCION_PROCESO`.

Los datos de demostración incluyen dos cuestionarios ya vencidos (candidatos 1020 y 1021), pensados para mostrar
cómo el CU026 los vence cuando el candidato intenta ingresar. Con el CU032 habilitado, el proceso los finaliza a los
15 segundos de iniciar la aplicación. Para mostrar ese caso del CU026, poner
`app.proceso.finalizar-cuestionarios.habilitado=false`.

## Base de datos

- **Ver las tablas (opcional):** `docker compose --profile tools up -d` levanta Adminer en http://localhost:8081
  (sistema: PostgreSQL, servidor: `db`, usuario y contraseña: `capital`, base: `capitalhumano`).
  La auditoría de altas, modificaciones y bajas está en `REGISTRO_AUDITORIA`.
- **Apagar la base:** `docker compose down` (conserva los datos).
- **Empezar de cero:** `docker compose down -v` borra el volumen; en la siguiente ejecución se vuelven a crear las
  tablas y los datos de demostración.

## Compilar

```bash
./mvnw clean package
```

El build ejecuta una prueba que levanta el contexto de Spring y se conecta a PostgreSQL, así que la base tiene que
estar levantada. Para compilar sin ella: `./mvnw clean package -DskipTests`.

## Estructura del proyecto

El diseño sigue el patrón BCE (Boundary – Control – Entity) con DAO y DTO. Las pantallas solo hablan con su gestor,
los gestores con los DAO y las entidades, y entre capas viajan DTO.

```
src/main/java/com/prueba/pruebatp/
├── boundary/   Controladores de las pantallas JavaFX (Pantalla...Controller) y navegación
├── services/   Gestores (control): lógica de cada caso de uso, con sus transacciones
├── DAO/        Interfaces de acceso a datos (Spring Data JPA)
├── DTO/        Objetos de transferencia entre pantallas y gestores
├── domain/     Entidades JPA, reportes imprimibles y adaptadores (Excel)
├── enums/      Estados y tipos (EstadoCuestionario, ResultadoABM, ...)
└── config/     Carga de datos de demostración y planificador de procesos (CU032)

src/main/resources/
├── fxml/       Pantallas (FXML) y hojas de estilo (CSS)
└── application.properties
```
