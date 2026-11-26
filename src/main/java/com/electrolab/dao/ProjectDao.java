package com.electrolab.dao;

import com.electrolab.model.Project;
import com.electrolab.model.ProjectMaterial;
import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface ProjectDao {
    List<Project> findAll();
    List<Project> findRecent(int limit);
    Optional<Project> findById(int id);
    Optional<Project> findById(Connection connection, int id);
    Project create(Project project);
    boolean update(int id, Project project);
    boolean delete(int id);
    List<ProjectMaterial> findMaterials(int projectId);
    void assignMaterial(Connection connection, int projectId, int componentId, int quantity, String notes);
    boolean removeMaterial(int projectId, int componentId);
    int count();
    int countActive();
}