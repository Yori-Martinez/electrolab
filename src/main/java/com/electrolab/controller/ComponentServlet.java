package com.electrolab.controller;

import com.electrolab.config.AppContextListener;
import com.electrolab.dto.ComponentRequest;
import com.electrolab.service.ComponentService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet("/api/componentes/*")
public class ComponentServlet extends ApiServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        handle(request, response, () -> {
            String[] segments = pathSegments(request);
            ComponentService service = service(AppContextListener.COMPONENT_SERVICE, ComponentService.class);
            if (segments.length == 0) {
                json(response, HttpServletResponse.SC_OK, service.findAll(request.getParameter("search")));
            } else if (segments.length == 1 && "low-stock".equals(segments[0])) {
                json(response, HttpServletResponse.SC_OK, service.findLowStock());
            } else if (segments.length == 1) {
                json(response, HttpServletResponse.SC_OK, service.findById(parseId(segments[0], "componente")));
            } else {
                throw new com.electrolab.exception.NotFoundException("Ruta de componentes no encontrada");
            }
        });
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        handle(request, response, () -> {
            if (pathSegments(request).length != 0) {
                throw new com.electrolab.exception.BadRequestException("La ruta de creación debe ser /api/componentes");
            }
            json(response, HttpServletResponse.SC_CREATED,
                    service(AppContextListener.COMPONENT_SERVICE, ComponentService.class)
                            .create(readBody(request, ComponentRequest.class)));
        });
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) throws IOException {
        handle(request, response, () -> {
            String[] segments = pathSegments(request);
            if (segments.length != 1) {
                throw new com.electrolab.exception.BadRequestException("Se requiere el identificador de componente");
            }
            json(response, HttpServletResponse.SC_OK, service(AppContextListener.COMPONENT_SERVICE, ComponentService.class)
                    .update(parseId(segments[0], "componente"), readBody(request, ComponentRequest.class)));
        });
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) throws IOException {
        handle(request, response, () -> {
            String[] segments = pathSegments(request);
            if (segments.length != 1) {
                throw new com.electrolab.exception.BadRequestException("Se requiere el identificador de componente");
            }
            service(AppContextListener.COMPONENT_SERVICE, ComponentService.class)
                    .delete(parseId(segments[0], "componente"));
            noContent(response);
        });
    }
}