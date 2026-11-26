package com.electrolab.controller;

import com.electrolab.config.AppContextListener;
import com.electrolab.config.JsonMapper;
import com.electrolab.dto.ErrorResponse;
import com.electrolab.exception.BadRequestException;
import com.electrolab.exception.ConflictException;
import com.electrolab.exception.DataAccessException;
import com.electrolab.exception.NotFoundException;
import com.fasterxml.jackson.core.JsonProcessingException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.Arrays;

abstract class ApiServlet extends HttpServlet {
    protected String[] pathSegments(HttpServletRequest request) {
        String path = request.getPathInfo();
        if (path == null || path.isBlank() || "/".equals(path)) {
            return new String[0];
        }
        return Arrays.stream(path.split("/"))
                .filter(segment -> !segment.isBlank())
                .toArray(String[]::new);
    }

    protected int parseId(String value, String label) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new BadRequestException("El identificador de " + label + " no es válido");
        }
    }

    protected <T> T readBody(HttpServletRequest request, Class<T> type) throws IOException {
        try {
            return JsonMapper.get().readValue(request.getInputStream(), type);
        } catch (JsonProcessingException exception) {
            throw new BadRequestException("El cuerpo JSON no tiene un formato válido");
        }
    }

    protected void json(HttpServletResponse response, int status, Object body) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        if (body != null) {
            JsonMapper.get().writeValue(response.getOutputStream(), body);
        }
    }

    protected void noContent(HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_NO_CONTENT);
    }

    protected void handle(HttpServletRequest request, HttpServletResponse response, ApiAction action)
            throws IOException {
        try {
            action.run();
        } catch (BadRequestException exception) {
            error(response, HttpServletResponse.SC_BAD_REQUEST, "Solicitud inválida", exception.getMessage(), request);
        } catch (NotFoundException exception) {
            error(response, HttpServletResponse.SC_NOT_FOUND, "No encontrado", exception.getMessage(), request);
        } catch (ConflictException exception) {
            error(response, HttpServletResponse.SC_CONFLICT, "Conflicto", exception.getMessage(), request);
        } catch (DataAccessException exception) {
            if (exception.sqlState() != null && exception.sqlState().startsWith("23")) {
                error(response, HttpServletResponse.SC_CONFLICT, "Conflicto de integridad",
                        "La operación infringe una restricción de integridad", request);
            } else {
                getServletContext().log("Error de acceso a datos", exception);
                error(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Error interno",
                        "No se pudo completar la operación", request);
            }
        } catch (IOException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            getServletContext().log("Error procesando solicitud REST", exception);
            error(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Error interno",
                    "No se pudo completar la operación", request);
        }
    }

    protected <T> T service(String name, Class<T> type) {
        Object value = getServletContext().getAttribute(name);
        if (value == null) {
            throw new IllegalStateException("El servicio no está disponible: " + name);
        }
        return type.cast(value);
    }

    private void error(HttpServletResponse response, int status, String title, String message,
                       HttpServletRequest request) throws IOException {
        json(response, status, new ErrorResponse(Instant.now(), status, title, message, request.getRequestURI()));
    }

    @FunctionalInterface
    protected interface ApiAction {
        void run() throws IOException;
    }
}