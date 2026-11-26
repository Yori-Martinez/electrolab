# ElectroLab Workshop

Aplicación web para inventario electrónico y listas de materiales de proyectos. Implementada con Java 21, Maven/WAR, Tomcat 10.1, Servlets Jakarta, JDBC puro, HikariCP, Jackson, MySQL 8 y una interfaz HTML/CSS/JavaScript nativa.

Enlace de github: https://github.com/Yori-Martinez/electrolab

## Puesta en marcha con Docker Compose

Requisitos: Docker Engine y el plugin Docker Compose.

1. Copia `.env.example` a `.env` y sustituye las contraseñas de ejemplo por valores seguros.
2. Desde este directorio, ejecuta `docker compose up --build -d`.
3. Abre `http://localhost:8080` para la aplicación y `http://localhost:8081` para phpMyAdmin.
4. phpMyAdmin se conecta al host `db`; inicia sesión con `MYSQL_USER`/`MYSQL_PASSWORD` o con el usuario root y `MYSQL_ROOT_PASSWORD` del archivo `.env`.

MySQL ejecuta `init.sql` al inicializar un volumen vacío. Para conservar datos, no elimines el volumen `mysql_data`; el script de inicialización no vuelve a ejecutarse sobre una base de datos ya inicializada. Las credenciales predeterminadas de Compose son solo para desarrollo y deben cambiarse antes de desplegar.

## Compilación y pruebas

Con Maven 3.9+ y JDK 21: `mvn clean verify`. El artefacto de despliegue queda en `target/electrolab-workshop.war`. Las pruebas de DAO utilizan H2 en modo MySQL y no necesitan una instancia MySQL.

La construcción multi-stage del Dockerfile compila y ejecuta las pruebas Maven en la etapa `build`; Tomcat ejecuta el WAR como aplicación raíz.

## API REST

Todas las rutas usan JSON UTF-8. Las fechas `DATE` se intercambian como `YYYY-MM-DD`; las fechas de creación y actualización son ISO-8601.

| Método | Ruta | Acción |
|---|---|---|
| GET, POST | `/api/categorias` | Listar y crear categorías |
| GET, PUT, DELETE | `/api/categorias/{id}` | Consultar, actualizar y eliminar una categoría |
| GET, POST | `/api/componentes` | Buscar/listar (`?search=`) y crear componentes |
| GET | `/api/componentes/low-stock` | Listar componentes con `stock_actual <= stock_minimo` |
| GET, PUT, DELETE | `/api/componentes/{id}` | Consultar, actualizar y eliminar un componente |
| GET, POST | `/api/proyectos` | Listar y crear proyectos |
| GET, PUT, DELETE | `/api/proyectos/{id}` | Consultar, actualizar y eliminar un proyecto |
| GET, POST | `/api/proyectos/{id}/componentes` | Listar y asignar materiales BOM |
| DELETE | `/api/proyectos/{id}/componentes/{componenteId}` | Retirar una asignación BOM |
| GET | `/api/dashboard` | Indicadores, alertas y proyectos recientes |

Ejemplos de cuerpos de solicitud:

```json
{"name":"Sensores","description":"Medición y control","shelfLocation":"B-02"}
```

```json
{"sku":"SNS-TOF-01","name":"Sensor ToF","description":"Medición de distancia","stock":8,"minimumStock":3,"unitPrice":12.50,"specifications":"3.3V, I2C","categoryId":2}
```

```json
{"code":"PRJ-2026-05","name":"Robot educativo","description":"Plataforma móvil","owner":"Ana López","status":"PLANIFICACION","startDate":"2026-12-01","estimatedEndDate":"2027-03-01"}
```

```json
{"componentId":1,"quantity":2,"notes":"Sensores frontales"}
```

Los errores siguen el formato `{ "timestamp", "status", "error", "message", "path" }`. Los datos persistidos no se devuelven directamente: las respuestas usan DTOs.

## Variables de entorno

`DB_URL`, `DB_USER`, `DB_PASSWORD` y `DB_POOL_SIZE` configuran HikariCP. Compose crea la base `electrolab` y deriva las credenciales de `MYSQL_USER` y `MYSQL_PASSWORD`; `APP_PORT` y `PHPMYADMIN_PORT` permiten cambiar los puertos publicados.