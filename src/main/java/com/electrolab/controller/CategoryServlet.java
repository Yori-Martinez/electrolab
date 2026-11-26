package com.electrolab.controller;

import com.electrolab.config.AppContextListener;
import com.electrolab.dto.CategoryRequest;
import com.electrolab.service.CategoryService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet("/api/categorias/*")
public class CategoryServlet extends ApiServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        handle(request, response, () -> {
            String[] segments = pathSegments(request);
            CategoryService service = service(AppContextListener.CATEGORY_SERVICE, CategoryService.class);
            if (segments.length == 0) {
                json(response, HttpServletResponse.SC_OK, service.findAll());
            } else if (segments.length == 1) {
                json(response, HttpServletResponse.SC_OK, service.findById(parseId(segments[0], "categoría")));
            } else {
                throw new com.electrolab.exception.NotFoundException("Ruta de categorías no encontrada");
            }
        });
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        handle(request, response, () -> {
            if (pathSegments(request).length != 0) {
                throw new com.electrolab.exception.BadRequestException("La ruta de creación debe ser /api/categorias");
            }
            CategoryRequest body = readBody(request, CategoryRequest.class);
            json(response, HttpServletResponse.SC_CREATED,
                    service(AppContextListener.CATEGORY_SERVICE, CategoryService.class).create(body));
        });
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) throws IOException {
        handle(request, response, () -> {
            String[] segments = pathSegments(request);
            if (segments.length != 1) {
                throw new com.electrolab.exception.BadRequestException("Se requiere el identificador de categoría");
            }
            CategoryRequest body = readBody(request, CategoryRequest.class);
            json(response, HttpServletResponse.SC_OK, service(AppContextListener.CATEGORY_SERVICE, CategoryService.class)
                    .update(parseId(segments[0], "categoría"), body));
        });
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) throws IOException {
        handle(request, response, () -> {
            String[] segments = pathSegments(request);
            if (segments.length != 1) {
                throw new com.electrolab.exception.BadRequestException("Se requiere el identificador de categoría");
            }
            service(AppContextListener.CATEGORY_SERVICE, CategoryService.class)
                    .delete(parseId(segments[0], "categoría"));
            noContent(response);
        });
    }
}