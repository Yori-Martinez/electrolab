package com.electrolab.service;

import com.electrolab.dao.CategoryDao;
import com.electrolab.dto.CategoryRequest;
import com.electrolab.exception.BadRequestException;
import com.electrolab.exception.NotFoundException;
import com.electrolab.model.Category;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {
    private static final int CATEGORY_ID = 4;

    @Mock
    private CategoryDao categoryDao;

    private CategoryService service;

    @BeforeEach
    void setUp() {
        service = new CategoryService(categoryDao);
    }

    @Test
    void findAllMapsCategoriesToResponses() {
        Category category = category(CATEGORY_ID, "Sensores", "Distancia", "B-02");
        when(categoryDao.findAll()).thenReturn(List.of(category));

        var responses = service.findAll();

        assertEquals(1, responses.size());
        assertEquals(CATEGORY_ID, responses.getFirst().id());
        assertEquals("Sensores", responses.getFirst().name());
        assertEquals("Distancia", responses.getFirst().description());
        assertEquals("B-02", responses.getFirst().shelfLocation());
    }

    @Test
    void findByIdReturnsCategoryAndRejectsInvalidOrUnknownIds() {
        Category category = category(CATEGORY_ID, "Sensores", null, "B-02");
        when(categoryDao.findById(CATEGORY_ID)).thenReturn(Optional.of(category));

        var response = service.findById(CATEGORY_ID);

        assertEquals(CATEGORY_ID, response.id());
        assertEquals("Sensores", response.name());
        assertThrows(BadRequestException.class, () -> service.findById(0));
        when(categoryDao.findById(99)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.findById(99));
    }

    @Test
    void createNormalizesFieldsBeforePersisting() {
        Category stored = category(CATEGORY_ID, "Sensores", null, "B-02");
        when(categoryDao.create(any(Category.class))).thenReturn(stored);

        var response = service.create(new CategoryRequest(" Sensores ", "  ", " B-02 "));

        assertEquals(CATEGORY_ID, response.id());
        assertEquals("Sensores", response.name());
        assertEquals("B-02", response.shelfLocation());
        verify(categoryDao).create(org.mockito.ArgumentMatchers.argThat(request ->
                request.id() == 0 && request.name().equals("Sensores")
                        && request.description() == null && request.shelfLocation().equals("B-02")));
    }

    @Test
    void createRejectsMissingOrInvalidRequestBeforePersisting() {
        assertThrows(BadRequestException.class, () -> service.create(null));
        assertThrows(BadRequestException.class,
                () -> service.create(new CategoryRequest("  ", null, "B-02")));

        verify(categoryDao, never()).create(any(Category.class));
    }

    @Test
    void updateReturnsUpdatedCategoryAndReportsMissingCategory() {
        Category updated = category(CATEGORY_ID, "Sensores", "Actualizada", "B-03");
        when(categoryDao.update(CATEGORY_ID, new Category(0, "Sensores", "Actualizada", "B-03", null)))
                .thenReturn(true);
        when(categoryDao.findById(CATEGORY_ID)).thenReturn(Optional.of(updated));

        var response = service.update(CATEGORY_ID,
                new CategoryRequest(" Sensores ", "Actualizada", " B-03 "));

        assertEquals("Actualizada", response.description());
        assertEquals("B-03", response.shelfLocation());

        when(categoryDao.update(99, new Category(0, "Sensores", null, "B-03", null))).thenReturn(false);
        assertThrows(NotFoundException.class,
                () -> service.update(99, new CategoryRequest("Sensores", null, "B-03")));
        assertThrows(BadRequestException.class,
                () -> service.update(0, new CategoryRequest("Sensores", null, "B-03")));
    }

    @Test
    void deleteReportsUnknownCategory() {
        when(categoryDao.delete(CATEGORY_ID)).thenReturn(true);
        service.delete(CATEGORY_ID);
        verify(categoryDao).delete(CATEGORY_ID);

        when(categoryDao.delete(99)).thenReturn(false);
        assertThrows(NotFoundException.class, () -> service.delete(99));
        assertThrows(BadRequestException.class, () -> service.delete(-1));
    }

    private Category category(int id, String name, String description, String shelfLocation) {
        return new Category(id, name, description, shelfLocation, null);
    }
}