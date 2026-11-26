package com.electrolab.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ComponentResponse(int id, String sku, String name, String description, int stock, int minimumStock,
                                BigDecimal unitPrice, String specifications, int categoryId, String categoryName,
                                boolean lowStock, LocalDateTime createdAt, LocalDateTime updatedAt) {
}