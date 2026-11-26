package com.electrolab.dao.jdbc;

import com.electrolab.model.Category;
import com.electrolab.model.Component;
import com.electrolab.model.Project;
import com.electrolab.dao.CategoryDao;
import com.electrolab.dao.ComponentDao;
import com.electrolab.dao.ProjectDao;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcDaoIntegrationTest {
    private CategoryDao categoryDao;
    private ComponentDao componentDao;
    private ProjectDao projectDao;
    private JdbcDataSource dataSource;

    @BeforeEach
    void setUp() throws Exception {
        dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:electrolab" + System.nanoTime() + ";MODE=MySQL;DB_CLOSE_DELAY=-1");
        categoryDao = new JdbcCategoryDao(dataSource);
        componentDao = new JdbcComponentDao(dataSource);
        projectDao = new JdbcProjectDao(dataSource);
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE categorias (id INT AUTO_INCREMENT PRIMARY KEY, nombre VARCHAR(80) NOT NULL UNIQUE, " +
                    "descripcion VARCHAR(255), ubicacion_estanteria VARCHAR(60) NOT NULL, fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)");
            statement.execute("CREATE TABLE componentes (id INT AUTO_INCREMENT PRIMARY KEY, sku VARCHAR(40) NOT NULL UNIQUE, " +
                    "nombre VARCHAR(120) NOT NULL, descripcion CLOB, stock_actual INT NOT NULL DEFAULT 0, stock_minimo INT NOT NULL DEFAULT 5, " +
                    "precio_unitario DECIMAL(10,2) NOT NULL, especificaciones VARCHAR(255), categoria_id INT NOT NULL, " +
                    "fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, fecha_actualizacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                    "FOREIGN KEY (categoria_id) REFERENCES categorias(id) ON DELETE RESTRICT ON UPDATE CASCADE, " +
                    "CHECK (stock_actual >= 0), CHECK (stock_minimo >= 0), CHECK (precio_unitario >= 0))");
            statement.execute("CREATE TABLE proyectos (id INT AUTO_INCREMENT PRIMARY KEY, codigo VARCHAR(30) NOT NULL UNIQUE, " +
                    "nombre VARCHAR(120) NOT NULL, descripcion CLOB, responsable VARCHAR(100) NOT NULL, estado VARCHAR(20) NOT NULL, " +
                    "fecha_inicio DATE NOT NULL, fecha_fin_estimada DATE, fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)");
            statement.execute("CREATE TABLE proyecto_componentes (proyecto_id INT NOT NULL, componente_id INT NOT NULL, " +
                    "cantidad_asignada INT NOT NULL CHECK (cantidad_asignada > 0), notas VARCHAR(255), " +
                    "fecha_asignacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (proyecto_id, componente_id), " +
                    "FOREIGN KEY (proyecto_id) REFERENCES proyectos(id) ON DELETE CASCADE ON UPDATE CASCADE, " +
                    "FOREIGN KEY (componente_id) REFERENCES componentes(id) ON DELETE RESTRICT ON UPDATE CASCADE)");
        }
    }

    @Test
    void categoryAndComponentQueriesSupportInventoryAndLowStockAlerts() {
        Category category = categoryDao.create(new Category(0, "Sensores", "Medición", "B-02", null));
        Component lowStock = componentDao.create(component("SNS-01", "Sensor ToF", 2, 4, category.id()));
        componentDao.create(component("SNS-02", "Sensor ambiental", 12, 4, category.id()));

        assertEquals(2, componentDao.findAll("").size());
        assertEquals(1, componentDao.findAll("ToF").size());
        assertEquals(lowStock.id(), componentDao.findLowStock().getFirst().id());
        assertEquals("Sensores", componentDao.findById(lowStock.id()).orElseThrow().categoryName());
        assertEquals(2, componentDao.count());
        assertTrue(categoryDao.findById(category.id()).isPresent());
    }

    @Test
    void projectBomCanBeAssignedAndRemovedInAnExplicitTransaction() throws Exception {
        Category category = categoryDao.create(new Category(0, "Control", null, "A-01", null));
        Component component = componentDao.create(component("MCU-01", "ESP32", 4, 2, category.id()));
        Project project = projectDao.create(new Project(0, "PRJ-TEST", "Robot de prueba", null, "Equipo", "EN_PROGRESO",
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 1), null));

        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            assertTrue(projectDao.findById(connection, project.id()).isPresent());
            assertTrue(componentDao.findById(connection, component.id()).isPresent());
            projectDao.assignMaterial(connection, project.id(), component.id(), 2, "Control principal");
            connection.commit();
        }

        assertEquals(1, projectDao.findMaterials(project.id()).size());
        assertEquals(2, projectDao.findMaterials(project.id()).getFirst().assignedQuantity());
        assertEquals(1, projectDao.countActive());
        assertTrue(projectDao.removeMaterial(project.id(), component.id()));
        assertTrue(projectDao.findMaterials(project.id()).isEmpty());
        assertFalse(projectDao.findById(999).isPresent());
    }

    private Component component(String sku, String name, int stock, int minimumStock, int categoryId) {
        return new Component(0, sku, name, null, stock, minimumStock, new BigDecimal("3.50"), null,
                categoryId, null, null, null);
    }
}