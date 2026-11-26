package com.electrolab.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Component(int id, String sku, String name, String description, int stock, int minimumStock,
                        BigDecimal unitPrice, String specifications, int categoryId, String categoryName,
                        LocalDateTime createdAt, LocalDateTime updatedAt) {
}