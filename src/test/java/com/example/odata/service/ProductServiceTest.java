package com.example.odata.service;

import com.example.odata.entity.Category;
import com.example.odata.entity.Product;
import com.example.odata.entity.Supplier;
import com.example.odata.repository.CategoryRepository;
import com.example.odata.repository.ProductRepository;
import com.example.odata.repository.SupplierRepository;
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
class ProductServiceTest {

    @Mock ProductRepository productRepository;
    @Mock CategoryRepository categoryRepository;
    @Mock SupplierRepository supplierRepository;
    @InjectMocks ProductService productService;

    @Test
    void findById_존재하는ID_제품반환() throws ODataApplicationException {
        Product product = Product.builder().name("테스트").build();
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        Product result = productService.findById(1L);

        assertThat(result).isEqualTo(product);
    }

    @Test
    void findById_미존재ID_404예외() {
        when(productRepository.findById(99999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.findById(99999L))
                .isInstanceOf(ODataApplicationException.class)
                .satisfies(e -> assertThat(((ODataApplicationException) e).getStatusCode()).isEqualTo(404));
    }

    @Test
    void create_정상케이스_제품저장() throws ODataApplicationException {
        Category category = new Category("전자제품", "desc");
        Supplier supplier = Supplier.builder().name("삼성").build();
        Product saved = Product.builder().name("갤럭시").category(category).supplier(supplier).build();

        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(supplierRepository.findById(1L)).thenReturn(Optional.of(supplier));
        when(productRepository.save(any(Product.class))).thenReturn(saved);

        Product result = productService.create("갤럭시", "스마트폰", 1200000, 4.8, 1L, 1L);

        assertThat(result.getName()).isEqualTo("갤럭시");
        verify(productRepository).save(any(Product.class));
    }

    @Test
    void create_name누락_400예외() {
        assertThatThrownBy(() -> productService.create(null, "desc", 1000, 4.0, 1L, 1L))
                .isInstanceOf(ODataApplicationException.class)
                .satisfies(e -> assertThat(((ODataApplicationException) e).getStatusCode()).isEqualTo(400));
    }

    @Test
    void create_미존재categoryId_404예외() {
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.create("테스트", "desc", 1000, 4.0, 99L, null))
                .isInstanceOf(ODataApplicationException.class)
                .satisfies(e -> assertThat(((ODataApplicationException) e).getStatusCode()).isEqualTo(404));
    }

    @Test
    void create_미존재supplierId_404예외() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(new Category("전자제품", "desc")));
        when(supplierRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.create("테스트", "desc", 1000, 4.0, 1L, 99L))
                .isInstanceOf(ODataApplicationException.class)
                .satisfies(e -> assertThat(((ODataApplicationException) e).getStatusCode()).isEqualTo(404));
    }

    @Test
    void update_정상케이스() throws ODataApplicationException {
        Product existing = Product.builder().name("기존").build();
        Product updated = Product.builder().name("수정됨").build();

        when(productRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(productRepository.save(any(Product.class))).thenReturn(updated);

        Product result = productService.update(1L, "수정됨", null, null, null, null, null);

        verify(productRepository).save(existing);
        assertThat(result.getName()).isEqualTo("수정됨");
    }

    @Test
    void patch_null필드는_기존값유지() throws ODataApplicationException {
        Product existing = Product.builder().name("기존이름").description("기존설명").price(1000).rating(4.0).build();
        when(productRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(productRepository.save(any(Product.class))).thenReturn(existing);

        productService.patch(1L, null, "새설명", null, null, null, null);

        verify(productRepository).save(argThat(p ->
                p.getName().equals("기존이름") && p.getDescription().equals("새설명")
        ));
    }

    @Test
    void delete_정상케이스() throws ODataApplicationException {
        Product product = Product.builder().name("삭제대상").build();
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        productService.delete(1L);

        verify(productRepository).deleteById(1L);
    }

    @Test
    void delete_미존재ID_404예외() {
        when(productRepository.findById(99999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.delete(99999L))
                .isInstanceOf(ODataApplicationException.class)
                .satisfies(e -> assertThat(((ODataApplicationException) e).getStatusCode()).isEqualTo(404));
    }
}
