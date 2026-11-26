package com.electrolab.dao;

import com.electrolab.model.Component;
import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface ComponentDao {
    List<Component> findAll(String search);
    List<Component> findLowStock();
    Optional<Component> findById(int id);
    Optional<Component> findById(Connection connection, int id);
    Component create(Component component);
    boolean update(int id, Component component);
    boolean delete(int id);
    int count();
}