package com.electrolab.service;

import com.electrolab.dao.CategoryDao;
import com.electrolab.dao.ComponentDao;
import com.electrolab.dto.ComponentRequest;
import com.electrolab.exception.BadRequestException;
import com.electrolab.exception.NotFoundException;
import com.electrolab.model.Category;
import com.electrolab.model.Component;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ComponentServiceTest {
    @Mock
    private ComponentDao componentDao;
    @Mock
    private CategoryDao categoryDao;
    private ComponentService service;

    @BeforeEach
    void setUp() {
        service = new ComponentService(componentDao, categoryDao);
    }

    @Test
    void rejectsNegativeStockBeforePersisting() {
        ComponentRequest request = new ComponentRequest("SKU-1", "Resistencia", null, -1, 3,
                new BigDecimal("0.10"), null, 2);

        assertThrows(BadRequestException.class, () -> service.create(request));
        verify(componentDao, never()).create(any());
    }

    @Test
    void rejectsUnknownCategory() {
        when(categoryDao.findById(90)).thenReturn(Optional.empty());
        ComponentRequest request = new ComponentRequest("SKU-1", "Resistencia", null, 2, 3,
                new BigDecimal("0.10"), null, 90);

        assertThrows(NotFoundException.class, () -> service.create(request));
        verify(componentDao, never()).create(any());
    }

    @Test
    void mapsStockAlertIntoTheResponseDto() {
        Category category = new Category(2, "Pasivos", null, "E-01", null);
        Component component = new Component(7, "SKU-7", "Resistencia", null, 3, 3,
                new BigDecimal("0.10"), null, category.id(), category.name(), null, null);
        when(categoryDao.findById(2)).thenReturn(Optional.of(category));
        when(componentDao.create(any())).thenReturn(component);

        var response = service.create(new ComponentRequest("SKU-7", "Resistencia", null, 3, 3,
                new BigDecimal("0.10"), null, 2));

        assertEquals(true, response.lowStock());
        assertEquals("Pasivos", response.categoryName());
    }
}