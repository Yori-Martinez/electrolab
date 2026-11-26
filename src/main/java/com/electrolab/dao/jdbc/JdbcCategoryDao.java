package com.electrolab.dao.jdbc;

import com.electrolab.dao.CategoryDao;
import com.electrolab.model.Category;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcCategoryDao extends JdbcDao implements CategoryDao {
    private final DataSource dataSource;

    public JdbcCategoryDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<Category> findAll() {
        String sql = "SELECT id, nombre, descripcion, ubicacion_estanteria, fecha_creacion FROM categorias ORDER BY nombre";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            List<Category> categories = new ArrayList<>();
            while (resultSet.next()) {
                categories.add(map(resultSet));
            }
            return categories;
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public Optional<Category> findById(int id) {
        String sql = "SELECT id, nombre, descripcion, ubicacion_estanteria, fecha_creacion FROM categorias WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(map(resultSet)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public Category create(Category category) {
        String sql = "INSERT INTO categorias (nombre, descripcion, ubicacion_estanteria) VALUES (?, ?, ?)";
        int id;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, category.name());
            statement.setString(2, category.description());
            statement.setString(3, category.shelfLocation());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No se generó el identificador de categoría");
                }
                id = keys.getInt(1);
            }
        } catch (SQLException exception) {
            throw failure(exception);
        }
        return findById(id).orElseThrow();
    }

    @Override
    public boolean update(int id, Category category) {
        String sql = "UPDATE categorias SET nombre = ?, descripcion = ?, ubicacion_estanteria = ? WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, category.name());
            statement.setString(2, category.description());
            statement.setString(3, category.shelfLocation());
            statement.setInt(4, id);
            return statement.executeUpdate() == 1;
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    @Override
    public boolean delete(int id) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM categorias WHERE id = ?")) {
            statement.setInt(1, id);
            return statement.executeUpdate() == 1;
        } catch (SQLException exception) {
            throw failure(exception);
        }
    }

    private Category map(ResultSet resultSet) throws SQLException {
        return new Category(resultSet.getInt("id"), resultSet.getString("nombre"),
                resultSet.getString("descripcion"), resultSet.getString("ubicacion_estanteria"),
                resultSet.getTimestamp("fecha_creacion").toLocalDateTime());
    }
}