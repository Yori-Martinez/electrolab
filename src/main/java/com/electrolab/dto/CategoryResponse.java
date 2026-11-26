package com.electrolab.dto;

import java.time.LocalDateTime;

public record CategoryResponse(int id, String name, String description, String shelfLocation, LocalDateTime createdAt) {
}