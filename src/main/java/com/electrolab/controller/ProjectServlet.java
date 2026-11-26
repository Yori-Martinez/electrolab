package com.electrolab.controller;

import com.electrolab.config.AppContextListener;
import com.electrolab.dto.ProjectMaterialRequest;
import com.electrolab.dto.ProjectRequest;
import com.electrolab.service.ProjectService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet("/api/proyectos/*")
public class ProjectServlet extends ApiServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        handle(request, response, () -> {
            String[] segments = pathSegments(request);
            ProjectService service = service(AppContextListener.PROJECT_SERVICE, ProjectService.class);
            if (segments.length == 0) {
                json(response, HttpServletResponse.SC_OK, service.findAll());
            } else if (segments.length == 1) {
                json(response, HttpServletResponse.SC_OK, service.findById(parseId(segments[0], "proyecto")));
            } else if (segments.length == 2 && "componentes".equals(segments[1])) {
                json(response, HttpServletResponse.SC_OK, service.findMaterials(parseId(segments[0], "proyecto")));
            } else {
                throw new com.electrolab.exception.NotFoundException("Ruta de proyectos no encontrada");
            }
        });
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        handle(request, response, () -> {
            String[] segments = pathSegments(request);
            ProjectService service = service(AppContextListener.PROJECT_SERVICE, ProjectService.class);
            if (segments.length == 0) {
                json(response, HttpServletResponse.SC_CREATED,
                        service.create(readBody(request, ProjectRequest.class)));
            } else if (segments.length == 2 && "componentes".equals(segments[1])) {
                json(response, HttpServletResponse.SC_CREATED,
                        service.assignMaterial(parseId(segments[0], "proyecto"),
                                readBody(request, ProjectMaterialRequest.class)));
            } else {
                throw new com.electrolab.exception.NotFoundException("Ruta de proyectos no encontrada");
            }
        });
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) throws IOException {
        handle(request, response, () -> {
            String[] segments = pathSegments(request);
            if (segments.length != 1) {
                throw new com.electrolab.exception.BadRequestException("Se requiere el identificador de proyecto");
            }
            json(response, HttpServletResponse.SC_OK,
                    service(AppContextListener.PROJECT_SERVICE, ProjectService.class)
                            .update(parseId(segments[0], "proyecto"), readBody(request, ProjectRequest.class)));
        });
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) throws IOException {
        handle(request, response, () -> {
            String[] segments = pathSegments(request);
            ProjectService service = service(AppContextListener.PROJECT_SERVICE, ProjectService.class);
            if (segments.length == 1) {
                service.delete(parseId(segments[0], "proyecto"));
            } else if (segments.length == 3 && "componentes".equals(segments[1])) {
                service.removeMaterial(parseId(segments[0], "proyecto"), parseId(segments[2], "componente"));
            } else {
                throw new com.electrolab.exception.BadRequestException("Se requiere el identificador del proyecto o su componente");
            }
            noContent(response);
        });
    }
}