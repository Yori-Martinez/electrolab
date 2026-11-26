package com.electrolab.dao.jdbc;

import com.electrolab.dao.ProjectDao;
import com.electrolab.model.Project;
import com.electrolab.model.ProjectMaterial;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcProjectDao extends JdbcDao implements ProjectDao {
    private static final String SELECT_PROJECT = "SELECT id, codigo, nombre, descripcion, responsable, estado, " +
            "fecha_inicio, fecha_fin_estimada, fecha_creacion FROM proyectos ";
    private final DataSource dataSource;

    public JdbcProjectDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<Project> findAll() {
        return queryProjects(SELECT_PROJECT + "ORDER BY fecha_creacion DESC");
    }

    @Override
    public List<Project> findRecent(int limit) {
        String sql = SELECT_PROJECT + "ORDER BY fecha_creacion DESC LIMIT ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, Math.max(1, limit));
            try (ResultSet resultSet = statement.executeQuery()) {
                return collectProjects(resultSet);
            }
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public Optional<Project> findById(int id) {
        try (Connection connection = dataSource.getConnection()) {
            return findById(connection, id);
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public Optional<Project> findById(Connection connection, int id) {
        try (PreparedStatement statement = connection.prepareStatement(SELECT_PROJECT + "WHERE id = ?")) {
            statement.setInt(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(mapProject(resultSet)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public Project create(Project project) {
        String sql = "INSERT INTO proyectos (codigo, nombre, descripcion, responsable, estado, fecha_inicio, " +
                "fecha_fin_estimada) VALUES (?, ?, ?, ?, ?, ?, ?)";
        int id;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(statement, project);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No se generó el identificador del proyecto");
                }
                id = keys.getInt(1);
            }
        } catch (SQLException exception) {
            throw failure(exception);
        }
        return findById(id).orElseThrow();
    }

    @Override
    public boolean update(int id, Project project) {
        String sql = "UPDATE proyectos SET codigo = ?, nombre = ?, descripcion = ?, responsable = ?, estado = ?, " +
                "fecha_inicio = ?, fecha_fin_estimada = ? WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, project);
            statement.setInt(8, id);
            return statement.executeUpdate() == 1;
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public boolean delete(int id) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM proyectos WHERE id = ?")) {
            statement.setInt(1, id);
            return statement.executeUpdate() == 1;
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public List<ProjectMaterial> findMaterials(int projectId) {
        String sql = "SELECT pc.proyecto_id, pc.componente_id, c.sku, c.nombre, pc.cantidad_asignada, " +
                "pc.notas, pc.fecha_asignacion FROM proyecto_componentes pc " +
                "JOIN componentes c ON c.id = pc.componente_id WHERE pc.proyecto_id = ? ORDER BY c.nombre";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, projectId);
            try (ResultSet resultSet = statement.executeQuery()) {
                List<ProjectMaterial> materials = new ArrayList<>();
                while (resultSet.next()) {
                    materials.add(new ProjectMaterial(resultSet.getInt("proyecto_id"),
                            resultSet.getInt("componente_id"), resultSet.getString("sku"),
                            resultSet.getString("nombre"), resultSet.getInt("cantidad_asignada"),
                            resultSet.getString("notas"), resultSet.getTimestamp("fecha_asignacion").toLocalDateTime()));
                }
                return materials;
            }
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public void assignMaterial(Connection connection, int projectId, int componentId, int quantity, String notes) {
        String sql = "INSERT INTO proyecto_componentes (proyecto_id, componente_id, cantidad_asignada, notas) " +
                "VALUES (?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, projectId);
            statement.setInt(2, componentId);
            statement.setInt(3, quantity);
            statement.setString(4, notes);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public boolean removeMaterial(int projectId, int componentId) {
        String sql = "DELETE FROM proyecto_componentes WHERE proyecto_id = ? AND componente_id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, projectId);
            statement.setInt(2, componentId);
            return statement.executeUpdate() == 1;
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public int count() {
        return count("SELECT COUNT(*) FROM proyectos");
    }

    @Override
    public int countActive() {
        return count("SELECT COUNT(*) FROM proyectos WHERE estado IN ('PLANIFICACION', 'EN_PROGRESO')");
    }

    private List<Project> queryProjects(String sql) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            return collectProjects(resultSet);
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    private List<Project> collectProjects(ResultSet resultSet) throws SQLException {
        List<Project> projects = new ArrayList<>();
        while (resultSet.next()) {
            projects.add(mapProject(resultSet));
        }
        return projects;
    }

    private Project mapProject(ResultSet resultSet) throws SQLException {
        Date estimatedEnd = resultSet.getDate("fecha_fin_estimada");
        return new Project(resultSet.getInt("id"), resultSet.getString("codigo"), resultSet.getString("nombre"),
                resultSet.getString("descripcion"), resultSet.getString("responsable"),
                resultSet.getString("estado"), resultSet.getDate("fecha_inicio").toLocalDate(),
                estimatedEnd == null ? null : estimatedEnd.toLocalDate(),
                resultSet.getTimestamp("fecha_creacion").toLocalDateTime());
    }

    private void bind(PreparedStatement statement, Project project) throws SQLException {
        statement.setString(1, project.code());
        statement.setString(2, project.name());
        statement.setString(3, project.description());
        statement.setString(4, project.owner());
        statement.setString(5, project.status());
        statement.setDate(6, Date.valueOf(project.startDate()));
        if (project.estimatedEndDate() == null) {
            statement.setDate(7, null);
        } else {
            statement.setDate(7, Date.valueOf(project.estimatedEndDate()));
        }
    }

    private int count(String sql) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            resultSet.next();
            return resultSet.getInt(1);
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }
}