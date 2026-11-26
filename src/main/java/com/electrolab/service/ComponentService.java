package com.electrolab.service;

import com.electrolab.dao.CategoryDao;
import com.electrolab.dao.ComponentDao;
import com.electrolab.dto.ComponentRequest;
import com.electrolab.dto.ComponentResponse;
import com.electrolab.exception.BadRequestException;
import com.electrolab.exception.NotFoundException;
import com.electrolab.model.Component;
import java.math.BigDecimal;
import java.util.List;

public class ComponentService {
    private final ComponentDao componentDao;
    private final CategoryDao categoryDao;

    public ComponentService(ComponentDao componentDao, CategoryDao categoryDao) {
        this.componentDao = componentDao;
        this.categoryDao = categoryDao;
    }

    public List<ComponentResponse> findAll(String search) {
        return componentDao.findAll(search).stream().map(this::response).toList();
    }

    public List<ComponentResponse> findLowStock() {
        return componentDao.findLowStock().stream().map(this::response).toList();
    }

    public ComponentResponse findById(int id) {
        Validation.positiveId(id, "componente");
        return componentDao.findById(id).map(this::response)
                .orElseThrow(() -> new NotFoundException("No existe el componente solicitado"));
    }

    public ComponentResponse create(ComponentRequest request) {
        return response(componentDao.create(toModel(request)));
    }

    public ComponentResponse update(int id, ComponentRequest request) {
        Validation.positiveId(id, "componente");
        if (!componentDao.update(id, toModel(request))) {
            throw new NotFoundException("No existe el componente solicitado");
        }
        return findById(id);
    }

    public void delete(int id) {
        Validation.positiveId(id, "componente");
        if (!componentDao.delete(id)) {
            throw new NotFoundException("No existe el componente solicitado");
        }
    }

    private Component toModel(ComponentRequest request) {
        if (request == null) {
            throw new BadRequestException("El cuerpo JSON es obligatorio");
        }
        String sku = Validation.required(request.sku(), "sku", 40);
        String name = Validation.required(request.name(), "name", 120);
        if (request.stock() < 0 || request.minimumStock() < 0) {
            throw new BadRequestException("Las cantidades de stock no pueden ser negativas");
        }
        BigDecimal price = request.unitPrice();
        if (price == null || price.signum() < 0 || price.precision() > 10 || price.scale() > 2) {
            throw new BadRequestException("unitPrice debe ser un importe positivo con hasta dos decimales");
        }
        Validation.positiveId(request.categoryId(), "categoría");
        if (categoryDao.findById(request.categoryId()).isEmpty()) {
            throw new NotFoundException("No existe la categoría indicada");
        }
        return new Component(0, sku, name, Validation.optional(request.description(), "description", 65_535),
                request.stock(), request.minimumStock(), price, Validation.optional(request.specifications(), "specifications", 255),
                request.categoryId(), null, null, null);
    }

    private ComponentResponse response(Component component) {
        return new ComponentResponse(component.id(), component.sku(), component.name(), component.description(),
                component.stock(), component.minimumStock(), component.unitPrice(), component.specifications(),
                component.categoryId(), component.categoryName(), component.stock() <= component.minimumStock(),
                component.createdAt(), component.updatedAt());
    }
}