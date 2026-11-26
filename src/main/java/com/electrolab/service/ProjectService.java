package com.electrolab.service;

import com.electrolab.dao.ComponentDao;
import com.electrolab.dao.ProjectDao;
import com.electrolab.dto.ProjectMaterialRequest;
import com.electrolab.dto.ProjectMaterialResponse;
import com.electrolab.dto.ProjectRequest;
import com.electrolab.dto.ProjectResponse;
import com.electrolab.exception.BadRequestException;
import com.electrolab.exception.DataAccessException;
import com.electrolab.exception.NotFoundException;
import com.electrolab.model.Project;
import com.electrolab.model.ProjectMaterial;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;

public class ProjectService {
    private static final Set<String> STATUSES = Set.of("PLANIFICACION", "EN_PROGRESO", "COMPLETADO", "PAUSADO");

    private final ProjectDao projectDao;
    private final ComponentDao componentDao;
    private final DataSource dataSource;

    public ProjectService(ProjectDao projectDao, ComponentDao componentDao, DataSource dataSource) {
        this.projectDao = projectDao;
        this.componentDao = componentDao;
        this.dataSource = dataSource;
    }

    public List<ProjectResponse> findAll() {
        return projectDao.findAll().stream().map(this::response).toList();
    }

    public List<ProjectResponse> findRecent(int limit) {
        return projectDao.findRecent(limit).stream().map(this::response).toList();
    }

    public ProjectResponse findById(int id) {
        Validation.positiveId(id, "proyecto");
        return projectDao.findById(id).map(this::response)
                .orElseThrow(() -> new NotFoundException("No existe el proyecto solicitado"));
    }

    public ProjectResponse create(ProjectRequest request) {
        return response(projectDao.create(toModel(request)));
    }

    public ProjectResponse update(int id, ProjectRequest request) {
        Validation.positiveId(id, "proyecto");
        if (!projectDao.update(id, toModel(request))) {
            throw new NotFoundException("No existe el proyecto solicitado");
        }
        return findById(id);
    }

    public void delete(int id) {
        Validation.positiveId(id, "proyecto");
        if (!projectDao.delete(id)) {
            throw new NotFoundException("No existe el proyecto solicitado");
        }
    }

    public List<ProjectMaterialResponse> findMaterials(int projectId) {
        ensureProjectExists(projectId);
        return projectDao.findMaterials(projectId).stream().map(this::materialResponse).toList();
    }

    public ProjectMaterialResponse assignMaterial(int projectId, ProjectMaterialRequest request) {
        Validation.positiveId(projectId, "proyecto");
        if (request == null) {
            throw new BadRequestException("El cuerpo JSON es obligatorio");
        }
        Validation.positiveId(request.componentId(), "componente");
        if (request.quantity() <= 0) {
            throw new BadRequestException("quantity debe ser mayor que cero");
        }
        String notes = Validation.optional(request.notes(), "notes", 255);
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                if (projectDao.findById(connection, projectId).isEmpty()) {
                    throw new NotFoundException("No existe el proyecto solicitado");
                }
                if (componentDao.findById(connection, request.componentId()).isEmpty()) {
                    throw new NotFoundException("No existe el componente indicado");
                }
                projectDao.assignMaterial(connection, projectId, request.componentId(), request.quantity(), notes);
                connection.commit();
            } catch (RuntimeException | SQLException exception) {
                rollback(connection, exception);
                if (exception instanceof RuntimeException runtimeException) {
                    throw runtimeException;
                }
                throw new DataAccessException("No se pudo completar la asignación del componente", (SQLException) exception);
            }
        } catch (SQLException exception) {
            throw new DataAccessException("No se pudo abrir la transacción de asignación", exception);
        }
        return findMaterials(projectId).stream().filter(material -> material.componentId() == request.componentId())
                .findFirst().orElseThrow(() -> new NotFoundException("No se encontró la asignación creada"));
    }

    public void removeMaterial(int projectId, int componentId) {
        Validation.positiveId(projectId, "proyecto");
        Validation.positiveId(componentId, "componente");
        ensureProjectExists(projectId);
        if (!projectDao.removeMaterial(projectId, componentId)) {
            throw new NotFoundException("No existe esa asignación en la lista de materiales");
        }
    }

    private Project toModel(ProjectRequest request) {
        if (request == null) {
            throw new BadRequestException("El cuerpo JSON es obligatorio");
        }
        String code = Validation.required(request.code(), "code", 30);
        String name = Validation.required(request.name(), "name", 120);
        String owner = Validation.required(request.owner(), "owner", 100);
        String status = request.status() == null || request.status().isBlank()
                ? "PLANIFICACION" : request.status().trim().toUpperCase(java.util.Locale.ROOT);
        if (!STATUSES.contains(status)) {
            throw new BadRequestException("status debe ser PLANIFICACION, EN_PROGRESO, COMPLETADO o PAUSADO");
        }
        if (request.startDate() == null) {
            throw new BadRequestException("El campo startDate es obligatorio");
        }
        if (request.estimatedEndDate() != null && request.estimatedEndDate().isBefore(request.startDate())) {
            throw new BadRequestException("estimatedEndDate no puede preceder a startDate");
        }
        return new Project(0, code, name, Validation.optional(request.description(), "description", 65_535),
                owner, status, request.startDate(), request.estimatedEndDate(), null);
    }

    private ProjectResponse response(Project project) {
        List<ProjectMaterialResponse> materials = projectDao.findMaterials(project.id()).stream()
                .map(this::materialResponse).toList();
        return new ProjectResponse(project.id(), project.code(), project.name(), project.description(), project.owner(),
                project.status(), project.startDate(), project.estimatedEndDate(), project.createdAt(), materials);
    }

    private ProjectMaterialResponse materialResponse(ProjectMaterial material) {
        return new ProjectMaterialResponse(material.componentId(), material.sku(), material.componentName(),
                material.assignedQuantity(), material.notes(), material.assignedAt());
    }

    private void ensureProjectExists(int projectId) {
        Validation.positiveId(projectId, "proyecto");
        if (projectDao.findById(projectId).isEmpty()) {
            throw new NotFoundException("No existe el proyecto solicitado");
        }
    }

    private void rollback(Connection connection, Exception original) {
        try {
            connection.rollback();
        } catch (SQLException rollbackException) {
            original.addSuppressed(rollbackException);
        }
    }
}