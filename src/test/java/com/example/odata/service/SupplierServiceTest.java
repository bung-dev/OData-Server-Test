package com.example.odata.service;

import com.example.odata.entity.Supplier;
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
class SupplierServiceTest {

    @Mock SupplierRepository supplierRepository;
    @InjectMocks SupplierService supplierService;

    @Test
    void findById_존재하는ID_공급자반환() throws ODataApplicationException {
        Supplier supplier = Supplier.builder().name("삼성").build();
        when(supplierRepository.findById(1L)).thenReturn(Optional.of(supplier));

        Supplier result = supplierService.findById(1L);

        assertThat(result).isEqualTo(supplier);
    }

    @Test
    void findById_미존재ID_404예외() {
        when(supplierRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> supplierService.findById(99L))
                .isInstanceOf(ODataApplicationException.class)
                .satisfies(e -> assertThat(((ODataApplicationException) e).getStatusCode()).isEqualTo(404));
    }

    @Test
    void create_정상케이스() throws ODataApplicationException {
        Supplier saved = Supplier.builder().name("LG").email("lg@test.com").build();
        when(supplierRepository.save(any(Supplier.class))).thenReturn(saved);

        Supplier result = supplierService.create("LG", "lg@test.com", "02-1234", "서울");

        assertThat(result.getName()).isEqualTo("LG");
        verify(supplierRepository).save(any(Supplier.class));
    }

    @Test
    void create_name누락_400예외() {
        assertThatThrownBy(() -> supplierService.create(null, "email", "phone", "address"))
                .isInstanceOf(ODataApplicationException.class)
                .satisfies(e -> assertThat(((ODataApplicationException) e).getStatusCode()).isEqualTo(400));
    }

    @Test
    void update_정상케이스() throws ODataApplicationException {
        Supplier existing = Supplier.builder().name("기존").build();
        when(supplierRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(supplierRepository.save(any(Supplier.class))).thenReturn(existing);

        supplierService.update(1L, "수정됨", "new@email.com", "010-0000", "부산");

        verify(supplierRepository).save(existing);
        assertThat(existing.getName()).isEqualTo("수정됨");
    }

    @Test
    void delete_정상케이스() throws ODataApplicationException {
        Supplier supplier = Supplier.builder().name("삭제대상").build();
        when(supplierRepository.findById(1L)).thenReturn(Optional.of(supplier));

        supplierService.delete(1L);

        verify(supplierRepository).deleteById(1L);
    }

    @Test
    void delete_미존재ID_404예외() {
        when(supplierRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> supplierService.delete(99L))
                .isInstanceOf(ODataApplicationException.class)
                .satisfies(e -> assertThat(((ODataApplicationException) e).getStatusCode()).isEqualTo(404));
    }
}
