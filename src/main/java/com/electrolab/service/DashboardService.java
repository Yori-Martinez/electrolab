package com.electrolab.service;

import com.electrolab.dao.ComponentDao;
import com.electrolab.dao.ProjectDao;
import com.electrolab.dto.ComponentResponse;
import com.electrolab.dto.DashboardResponse;
import com.electrolab.dto.ProjectResponse;
import com.electrolab.model.Component;
import com.electrolab.model.Project;
import java.util.List;

public class DashboardService {
    private final ComponentDao componentDao;
    private final ProjectDao projectDao;

    public DashboardService(ComponentDao componentDao, ProjectDao projectDao) {
        this.componentDao = componentDao;
        this.projectDao = projectDao;
    }

    public DashboardResponse getDashboard() {
        List<Component> lowStock = componentDao.findLowStock();
        List<Project> recent = projectDao.findRecent(5);
        List<ComponentResponse> lowStockResponses = lowStock.stream().map(this::componentResponse).toList();
        List<ProjectResponse> recentResponses = recent.stream().map(this::projectResponse).toList();
        return new DashboardResponse(componentDao.count(), lowStock.size(), projectDao.count(),
                projectDao.countActive(), lowStockResponses, recentResponses);
    }

    private ComponentResponse componentResponse(Component component) {
        return new ComponentResponse(component.id(), component.sku(), component.name(), component.description(),
                component.stock(), component.minimumStock(), component.unitPrice(), component.specifications(),
                component.categoryId(), component.categoryName(), component.stock() <= component.minimumStock(),
                component.createdAt(), component.updatedAt());
    }

    private ProjectResponse projectResponse(Project project) {
        List<com.electrolab.dto.ProjectMaterialResponse> materials = projectDao.findMaterials(project.id()).stream()
                .map(material -> new com.electrolab.dto.ProjectMaterialResponse(material.componentId(), material.sku(),
                        material.componentName(), material.assignedQuantity(), material.notes(), material.assignedAt()))
                .toList();
        return new ProjectResponse(project.id(), project.code(), project.name(), project.description(), project.owner(),
                project.status(), project.startDate(), project.estimatedEndDate(), project.createdAt(), materials);
    }
}