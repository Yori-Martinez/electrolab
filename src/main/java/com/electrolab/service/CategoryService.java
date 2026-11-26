package com.electrolab.service;

import com.electrolab.dao.CategoryDao;
import com.electrolab.dto.CategoryRequest;
import com.electrolab.dto.CategoryResponse;
import com.electrolab.exception.NotFoundException;
import com.electrolab.model.Category;
import java.util.List;

public class CategoryService {
    private final CategoryDao categoryDao;

    public CategoryService(CategoryDao categoryDao) {
        this.categoryDao = categoryDao;
    }

    public List<CategoryResponse> findAll() {
        return categoryDao.findAll().stream().map(this::response).toList();
    }

    public CategoryResponse findById(int id) {
        Validation.positiveId(id, "categoría");
        return categoryDao.findById(id).map(this::response)
                .orElseThrow(() -> new NotFoundException("No existe la categoría solicitada"));
    }

    public CategoryResponse create(CategoryRequest request) {
        return response(categoryDao.create(toModel(request)));
    }

    public CategoryResponse update(int id, CategoryRequest request) {
        Validation.positiveId(id, "categoría");
        if (!categoryDao.update(id, toModel(request))) {
            throw new NotFoundException("No existe la categoría solicitada");
        }
        return findById(id);
    }

    public void delete(int id) {
        Validation.positiveId(id, "categoría");
        if (!categoryDao.delete(id)) {
            throw new NotFoundException("No existe la categoría solicitada");
        }
    }

    private Category toModel(CategoryRequest request) {
        if (request == null) {
            throw new com.electrolab.exception.BadRequestException("El cuerpo JSON es obligatorio");
        }
        return new Category(0, Validation.required(request.name(), "name", 80),
                Validation.optional(request.description(), "description", 255),
                Validation.required(request.shelfLocation(), "shelfLocation", 60), null);
    }

    private CategoryResponse response(Category category) {
        return new CategoryResponse(category.id(), category.name(), category.description(),
                category.shelfLocation(), category.createdAt());
    }
}