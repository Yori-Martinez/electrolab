package com.electrolab.service;

import com.electrolab.exception.BadRequestException;

final class Validation {
    private Validation() {
    }

    static String required(String value, String field, int maximumLength) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException("El campo " + field + " es obligatorio");
        }
        String normalized = value.trim();
        if (normalized.length() > maximumLength) {
            throw new BadRequestException("El campo " + field + " supera " + maximumLength + " caracteres");
        }
        return normalized;
    }

    static String optional(String value, String field, int maximumLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim();
        if (normalized.length() > maximumLength) {
            throw new BadRequestException("El campo " + field + " supera " + maximumLength + " caracteres");
        }
        return normalized;
    }

    static void positiveId(int id, String field) {
        if (id <= 0) {
            throw new BadRequestException("El identificador de " + field + " debe ser positivo");
        }
    }
}