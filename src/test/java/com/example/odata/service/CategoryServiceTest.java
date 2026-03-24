package com.example.odata.service;

import com.example.odata.entity.Category;
import com.example.odata.repository.CategoryRepository;
import org.apache.olingo.server.api.ODataApplicationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock CategoryRepository categoryRepository;
    @InjectMocks CategoryService categoryService;

    @Test
    void findById_존재하는ID_카테고리반환() throws ODataApplicationException {
        Category category = new Category("전자제품", "desc");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));

        Category result = categoryService.findById(1L);

        assertThat(result).isEqualTo(category);
    }

    @Test
    void findById_미존재ID_404예외() {
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.findById(99L))
                .isInstanceOf(ODataApplicationException.class)
                .satisfies(e -> assertThat(((ODataApplicationException) e).getStatusCode()).isEqualTo(404));
    }

    @Test
    void create_정상케이스() throws ODataApplicationException {
        Category saved = new Category("가구", "책상 의자");
        when(categoryRepository.save(any(Category.class))).thenReturn(saved);

        Category result = categoryService.create("가구", "책상 의자");

        assertThat(result.getName()).isEqualTo("가구");
        verify(categoryRepository).save(any(Category.class));
    }

    @Test
    void create_name누락_400예외() {
        assertThatThrownBy(() -> categoryService.create("", "desc"))
                .isInstanceOf(ODataApplicationException.class)
                .satisfies(e -> assertThat(((ODataApplicationException) e).getStatusCode()).isEqualTo(400));
    }

    @Test
    void update_정상케이스() throws ODataApplicationException {
        Category existing = new Category("기존", "기존설명");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(categoryRepository.save(any(Category.class))).thenReturn(existing);

        Category result = categoryService.update(1L, "수정됨", "새설명");

        verify(categoryRepository).save(existing);
        assertThat(existing.getName()).isEqualTo("수정됨");
    }

    @Test
    void delete_정상케이스() throws ODataApplicationException {
        Category category = new Category("삭제대상", "desc");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));

        categoryService.delete(1L);

        verify(categoryRepository).deleteById(1L);
    }

    @Test
    void delete_미존재ID_404예외() {
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.delete(99L))
                .isInstanceOf(ODataApplicationException.class)
                .satisfies(e -> assertThat(((ODataApplicationException) e).getStatusCode()).isEqualTo(404));
    }
}
