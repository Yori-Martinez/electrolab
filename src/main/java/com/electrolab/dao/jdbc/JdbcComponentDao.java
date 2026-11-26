package com.electrolab.dao.jdbc;

import com.electrolab.dao.ComponentDao;
import com.electrolab.model.Component;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcComponentDao extends JdbcDao implements ComponentDao {
    private static final String SELECT_COMPONENT = "SELECT c.id, c.sku, c.nombre, c.descripcion, c.stock_actual, " +
            "c.stock_minimo, c.precio_unitario, c.especificaciones, c.categoria_id, cat.nombre AS categoria_nombre, " +
            "c.fecha_creacion, c.fecha_actualizacion FROM componentes c JOIN categorias cat ON cat.id = c.categoria_id ";
    private final DataSource dataSource;

    public JdbcComponentDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<Component> findAll(String search) {
        String sql = SELECT_COMPONENT + "WHERE (? = '' OR c.nombre LIKE ? OR c.sku LIKE ?) ORDER BY c.nombre";
        String filter = search == null ? "" : search.trim();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, filter);
            statement.setString(2, "%" + filter + "%");
            statement.setString(3, "%" + filter + "%");
            try (ResultSet resultSet = statement.executeQuery()) {
                return collect(resultSet);
            }
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public List<Component> findLowStock() {
        String sql = SELECT_COMPONENT + "WHERE c.stock_actual <= c.stock_minimo ORDER BY c.stock_actual, c.nombre";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            return collect(resultSet);
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public Optional<Component> findById(int id) {
        try (Connection connection = dataSource.getConnection()) {
            return findById(connection, id);
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public Optional<Component> findById(Connection connection, int id) {
        try (PreparedStatement statement = connection.prepareStatement(SELECT_COMPONENT + "WHERE c.id = ?")) {
            statement.setInt(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(map(resultSet)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public Component create(Component component) {
        String sql = "INSERT INTO componentes (sku, nombre, descripcion, stock_actual, stock_minimo, precio_unitario, " +
                "especificaciones, categoria_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        int id;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(statement, component);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No se generó el identificador del componente");
                }
                id = keys.getInt(1);
            }
        } catch (SQLException exception) {
            throw failure(exception);
        }
        return findById(id).orElseThrow();
    }

    @Override
    public boolean update(int id, Component component) {
        String sql = "UPDATE componentes SET sku = ?, nombre = ?, descripcion = ?, stock_actual = ?, stock_minimo = ?, " +
                "precio_unitario = ?, especificaciones = ?, categoria_id = ? WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, component);
            statement.setInt(9, id);
            return statement.executeUpdate() == 1;
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public boolean delete(int id) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM componentes WHERE id = ?")) {
            statement.setInt(1, id);
            return statement.executeUpdate() == 1;
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public int count() {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM componentes");
             ResultSet resultSet = statement.executeQuery()) {
            resultSet.next();
            return resultSet.getInt(1);
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    private void bind(PreparedStatement statement, Component component) throws SQLException {
        statement.setString(1, component.sku());
        statement.setString(2, component.name());
        statement.setString(3, component.description());
        statement.setInt(4, component.stock());
        statement.setInt(5, component.minimumStock());
        statement.setBigDecimal(6, component.unitPrice());
        statement.setString(7, component.specifications());
        statement.setInt(8, component.categoryId());
    }

    private List<Component> collect(ResultSet resultSet) throws SQLException {
        List<Component> components = new ArrayList<>();
        while (resultSet.next()) {
            components.add(map(resultSet));
        }
        return components;
    }

    private Component map(ResultSet resultSet) throws SQLException {
        return new Component(resultSet.getInt("id"), resultSet.getString("sku"), resultSet.getString("nombre"),
                resultSet.getString("descripcion"), resultSet.getInt("stock_actual"),
                resultSet.getInt("stock_minimo"), resultSet.getBigDecimal("precio_unitario"),
                resultSet.getString("especificaciones"), resultSet.getInt("categoria_id"),
                resultSet.getString("categoria_nombre"), resultSet.getTimestamp("fecha_creacion").toLocalDateTime(),
                resultSet.getTimestamp("fecha_actualizacion").toLocalDateTime());
    }
}