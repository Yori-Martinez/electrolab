package com.electrolab.dao;

import com.electrolab.model.Category;
import java.util.List;
import java.util.Optional;

public interface CategoryDao {
    List<Category> findAll();
    Optional<Category> findById(int id);
    Category create(Category category);
    boolean update(int id, Category category);
    boolean delete(int id);
}