package com.electrolab.model;

import java.time.LocalDateTime;

public record Category(int id, String name, String description, String shelfLocation, LocalDateTime createdAt) {
}