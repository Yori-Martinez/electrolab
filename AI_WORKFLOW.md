## 1. Planteamiento y prompt principal

Para la práctica elegí montar una aplicación web de inventario y proyectos para un taller de electrónica y robótica
(**ElectroLab**), porque encaja bien con relaciones 1:N y N:M y permite meter lógica real de control de stock 
en las transacciones.

Antes de lanzar a Junie definí el stack (Maven, Tomcat 10, MySQL 8, JDBC puro con HikariCP y phpMyAdmin) 
y el modelo relacional de 4 tablas (`categorias`, `componentes`, `proyectos` y `proyecto_componentes`).
El prompt principal que le pasé a Junie CLI fue este:

> Necesito montar una aplicación web en Java para gestionar el inventario y los proyectos de un taller de electrónica ElectroLab), desplegada con Docker Compose. El stack tiene que ser Maven (empaquetado WAR), Apache Tomcat 10, MySQL 8, JDBC puro con `PreparedStatement` y pool de conexiones HikariCP, frontend en HTML/CSS/JS puro con `fetch` (sin mezclar Java en las vistas) y phpMyAdmin para consultar la base de datos.
>
> La base de datos se inicializa con `init.sql` y tiene 4 tablas: `categorias` (1:N con `componentes`), `componentes` (con SKU único, stock actual, stock mínimo, precio y FK a categoría con `ON DELETE RESTRICT`), `proyectos` (código único, responsable, estado y fechas) y `proyecto_componentes` (tabla intermedia N:M con clave primaria compuesta y `cantidad_asignada`, `ON DELETE CASCADE` hacia proyectos y `RESTRICT` hacia componentes). Incluye también datos de prueba realistas y algún componente bajo stock mínimo.
>
> Separa el backend estrictamente por capas (`controller`, `service`, `dao`, `model`, `dto`, `config`, `exception`) sin dependencias circulares y usando siempre DTOs en la API REST, con códigos HTTP correctos (200, 201, 204, 400, 404, 409, 500) y sin credenciales hardcodeadas (todo leído de variables de entorno desde `.env`). En la capa de servicio mete transacciones manuales para que al asignar, modificar o quitar componentes de un proyecto (o borrar un proyecto) se descuente o devuelva el stock atómicamente haciendo rollback si falta stock o algo falla.
>
> Añade tests en JUnit 5 y Mockito (usando H2 en modo MySQL para los DAO) cubriendo tanto casos normales como errores (duplicados, IDs inexistentes, stock insuficiente). Prepara un `Dockerfile` multi-stage, un `docker-compose.yml` con red interna, volumen nombrado, `healthcheck` en MySQL y `depends_on` con `service_healthy`, además de `.env.example` y un `README.md` completo.
> 


## 2. Decisiones técnicas

- **JDBC puro + HikariCP en lugar de JPA:** para tener control directo sobre las consultas preparadas, los errores de MySQL (duplicados o claves foráneas) y el cierre de recursos con `try-with-resources`.
- **Transacciones en la capa de servicio:** las operaciones que tocan stock y asignaciones (`proyecto_componentes`) comparten la misma conexión con `autoCommit(false)` para evitar descuadres si falla un paso intermedio.
- **Separación de DTOs y modelos:** los Servlets no devuelven ni reciben entidades internas de BD, así se controla exactamente qué datos entran y salen.
- **Despliegue reproducible:** `Dockerfile` en dos fases (compilar el WAR con Maven y copiarlo a Tomcat como `ROOT.war`) y `healthcheck` en MySQL para que Tomcat no intente conectar antes de que la base de datos esté lista.

## 3. Errores detectados y correcciones manuales

### Fallo al arrancar el contenedor `app` (`unhealthy` / HTTP 404)
Al levantar todo con `docker compose up --build -d`, los contenedores `db` y `phpmyadmin` arrancaron bien, pero `app` se quedaba en estado `unhealthy`.

1. **Diagnóstico:** revisando `docker inspect` vi que el healthcheck de `app` fallaba con `curl: (22) 404`. En los logs generales de Tomcat aparecía `One or more listeners failed to start`, así que miré el log interno del contenedor (`/usr/local/tomcat/logs/localhost*.log`) y encontré la causa real: `AppContextListener` lanzaba `java.sql.SQLException: No suitable driver` al crear el `HikariDataSource` en `DatabaseConfig.java`.
2. **Solución:** dentro de Tomcat, HikariCP no detectaba automáticamente el driver de MySQL solo con la URL JDBC. Edité manualmente `src/main/java/com/electrolab/config/DatabaseConfig.java` para registrar el driver de forma explícita:
   ```java[README.md](README.md)
   config.setDriverClassName("com.mysql.cj.jdbc.Driver");