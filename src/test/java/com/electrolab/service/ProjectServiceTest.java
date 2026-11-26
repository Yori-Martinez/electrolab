package com.electrolab.service;

import com.electrolab.dao.ComponentDao;
import com.electrolab.dao.ProjectDao;
import com.electrolab.dto.ProjectMaterialRequest;
import com.electrolab.dto.ProjectRequest;
import com.electrolab.exception.BadRequestException;
import com.electrolab.exception.NotFoundException;
import com.electrolab.model.Component;
import com.electrolab.model.Project;
import com.electrolab.model.ProjectMaterial;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {
    private static final int PROJECT_ID = 7;
    private static final int COMPONENT_ID = 12;
    private static final LocalDate START_DATE = LocalDate.of(2026, 11, 1);

    @Mock
    private ProjectDao projectDao;
    @Mock
    private ComponentDao componentDao;
    @Mock
    private DataSource dataSource;
    @Mock
    private Connection connection;

    private ProjectService service;

    @BeforeEach
    void setUp() {
        service = new ProjectService(projectDao, componentDao, dataSource);
    }

    @Test
    void findAllAndFindRecentMapProjectAndMaterialResponses() {
        Project project = project(PROJECT_ID, "PRJ-2026-07", "Robot móvil", "EN_PROGRESO");
        ProjectMaterial material = material(PROJECT_ID, COMPONENT_ID, 2);
        when(projectDao.findAll()).thenReturn(List.of(project));
        when(projectDao.findRecent(3)).thenReturn(List.of(project));
        when(projectDao.findMaterials(PROJECT_ID)).thenReturn(List.of(material));

        var all = service.findAll();
        var recent = service.findRecent(3);

        assertEquals(1, all.size());
        assertEquals("PRJ-2026-07", all.getFirst().code());
        assertEquals("EN_PROGRESO", all.getFirst().status());
        assertEquals(COMPONENT_ID, all.getFirst().components().getFirst().componentId());
        assertEquals(2, all.getFirst().components().getFirst().quantity());
        assertEquals("Robot móvil", recent.getFirst().name());
        verify(projectDao).findRecent(3);
    }

    @Test
    void findByIdReturnsProjectAndRejectsInvalidOrUnknownIds() {
        when(projectDao.findById(PROJECT_ID)).thenReturn(Optional.of(project(
                PROJECT_ID, "PRJ-2026-07", "Robot móvil", "EN_PROGRESO")));
        when(projectDao.findMaterials(PROJECT_ID)).thenReturn(List.of());

        var response = service.findById(PROJECT_ID);

        assertEquals(PROJECT_ID, response.id());
        assertEquals("Robot móvil", response.name());
        assertThrows(BadRequestException.class, () -> service.findById(0));
        when(projectDao.findById(99)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.findById(99));
    }

    @Test
    void createNormalizesRequestAndDefaultsStatus() {
        Project stored = project(PROJECT_ID, "PRJ-2026-07", "Robot móvil", "PLANIFICACION");
        when(projectDao.create(any(Project.class))).thenReturn(stored);
        when(projectDao.findMaterials(PROJECT_ID)).thenReturn(List.of());

        var response = service.create(new ProjectRequest(" PRJ-2026-07 ", " Robot móvil ", "  ",
                " Lucía ", null, START_DATE, null));

        assertEquals("PLANIFICACION", response.status());
        assertEquals("Lucía", response.owner());
        verify(projectDao).create(org.mockito.ArgumentMatchers.argThat(request ->
                request.id() == 0 && request.code().equals("PRJ-2026-07")
                        && request.name().equals("Robot móvil") && request.description() == null
                        && request.owner().equals("Lucía") && request.status().equals("PLANIFICACION")));
    }

    @Test
    void createRejectsInvalidStatusDatesAndMissingFieldsBeforePersisting() {
        assertThrows(BadRequestException.class, () -> service.create(null));
        assertThrows(BadRequestException.class, () -> service.create(request("desconocido", START_DATE,
                null)));
        assertThrows(BadRequestException.class, () -> service.create(request("EN_PROGRESO", null,
                null)));
        assertThrows(BadRequestException.class, () -> service.create(request("EN_PROGRESO", START_DATE,
                START_DATE.minusDays(1))));
        assertThrows(BadRequestException.class, () -> service.create(new ProjectRequest(" ", "Proyecto",
                null, "Responsable", "PLANIFICACION", START_DATE, null)));

        verify(projectDao, never()).create(any(Project.class));
    }

    @Test
    void updateReturnsUpdatedProjectAndDeleteRejectsMissingProject() {
        Project updated = project(PROJECT_ID, "PRJ-2026-07", "Robot actualizado", "PAUSADO");
        when(projectDao.update(PROJECT_ID, new Project(0, "PRJ-2026-07", "Robot actualizado", null,
                "Lucía", "PAUSADO", START_DATE, null, null))).thenReturn(true);
        when(projectDao.findById(PROJECT_ID)).thenReturn(Optional.of(updated));
        when(projectDao.findMaterials(PROJECT_ID)).thenReturn(List.of());

        var response = service.update(PROJECT_ID, new ProjectRequest("PRJ-2026-07", "Robot actualizado",
                null, "Lucía", "pausado", START_DATE, null));

        assertEquals("PAUSADO", response.status());
        assertThrows(NotFoundException.class, () -> service.update(99, new ProjectRequest("PRJ-2026-99",
                "Proyecto", null, "Responsable", "PLANIFICACION", START_DATE, null)));

        when(projectDao.delete(PROJECT_ID)).thenReturn(true);
        service.delete(PROJECT_ID);
        when(projectDao.delete(99)).thenReturn(false);
        assertThrows(NotFoundException.class, () -> service.delete(99));
        assertThrows(BadRequestException.class, () -> service.delete(0));
    }

    @Test
    void assignMaterialCommitsTransactionAndReturnsAssignment() throws SQLException {
        Project project = project(PROJECT_ID, "PRJ-2026-07", "Robot móvil", "EN_PROGRESO");
        ProjectMaterial assigned = material(PROJECT_ID, COMPONENT_ID, 3);
        when(dataSource.getConnection()).thenReturn(connection);
        when(projectDao.findById(connection, PROJECT_ID)).thenReturn(Optional.of(project));
        when(componentDao.findById(connection, COMPONENT_ID)).thenReturn(Optional.of(component(COMPONENT_ID)));
        when(projectDao.findMaterials(PROJECT_ID)).thenReturn(List.of(assigned));

        var response = service.assignMaterial(PROJECT_ID,
                new ProjectMaterialRequest(COMPONENT_ID, 3, "  Placa principal  "));

        assertEquals(COMPONENT_ID, response.componentId());
        assertEquals(3, response.quantity());
        verify(connection).setAutoCommit(false);
        verify(projectDao).assignMaterial(connection, PROJECT_ID, COMPONENT_ID, 3, "Placa principal");
        verify(connection).commit();
        verify(connection, never()).rollback();
    }

    @Test
    void assignMaterialRollsBackWhenComponentDoesNotExist() throws SQLException {
        when(dataSource.getConnection()).thenReturn(connection);
        when(projectDao.findById(connection, PROJECT_ID)).thenReturn(Optional.of(
                project(PROJECT_ID, "PRJ-2026-07", "Robot móvil", "EN_PROGRESO")));
        when(componentDao.findById(connection, COMPONENT_ID)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.assignMaterial(PROJECT_ID,
                new ProjectMaterialRequest(COMPONENT_ID, 1, null)));

        verify(connection).rollback();
        verify(connection, never()).commit();
        verify(projectDao, never()).assignMaterial(any(Connection.class), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.any());
    }

    @Test
    void assignMaterialRejectsInvalidInputBeforeOpeningTransaction() {
        assertThrows(BadRequestException.class, () -> service.assignMaterial(PROJECT_ID,
                new ProjectMaterialRequest(COMPONENT_ID, 0, null)));
        assertThrows(BadRequestException.class, () -> service.assignMaterial(0,
                new ProjectMaterialRequest(COMPONENT_ID, 1, null)));
        assertThrows(BadRequestException.class, () -> service.assignMaterial(PROJECT_ID, null));

        verify(dataSource, never()).getConnection();
    }

    @Test
    void findAndRemoveMaterialsRequireAnExistingProjectAndAssignment() {
        when(projectDao.findById(PROJECT_ID)).thenReturn(Optional.of(
                project(PROJECT_ID, "PRJ-2026-07", "Robot móvil", "EN_PROGRESO")));
        when(projectDao.findMaterials(PROJECT_ID)).thenReturn(List.of(material(PROJECT_ID, COMPONENT_ID, 2)));

        var materials = service.findMaterials(PROJECT_ID);

        assertEquals(1, materials.size());
        assertEquals(COMPONENT_ID, materials.getFirst().componentId());
        when(projectDao.findById(99)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.findMaterials(99));

        when(projectDao.removeMaterial(PROJECT_ID, COMPONENT_ID)).thenReturn(true);
        service.removeMaterial(PROJECT_ID, COMPONENT_ID);
        when(projectDao.removeMaterial(PROJECT_ID, 99)).thenReturn(false);
        assertThrows(NotFoundException.class, () -> service.removeMaterial(PROJECT_ID, 99));
        assertThrows(BadRequestException.class, () -> service.removeMaterial(0, COMPONENT_ID));
    }

    private ProjectRequest request(String status, LocalDate startDate, LocalDate estimatedEndDate) {
        return new ProjectRequest("PRJ-2026-07", "Robot móvil", null, "Lucía", status,
                startDate, estimatedEndDate);
    }

    private Project project(int id, String code, String name, String status) {
        return new Project(id, code, name, null, "Lucía", status, START_DATE, null, null);
    }

    private ProjectMaterial material(int projectId, int componentId, int quantity) {
        return new ProjectMaterial(projectId, componentId, "SNS-HCSR04", "Sensor ultrasónico",
                quantity, "Uso de prueba", null);
    }

    private Component component(int id) {
        return new Component(id, "SNS-HCSR04", "Sensor ultrasónico", null, 5, 2,
                new BigDecimal("2.40"), null, 3, "Sensores", null, null);
    }
}