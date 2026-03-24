package com.example.odata.service;

import com.example.odata.entity.Supplier;
import com.example.odata.exception.ODataErrorHelper;
import com.example.odata.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import org.apache.olingo.server.api.ODataApplicationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SupplierService {

    private final SupplierRepository supplierRepository;

    public List<Supplier> findAll() {
        return supplierRepository.findAll();
    }

    public Supplier findById(Long id) throws ODataApplicationException {
        return supplierRepository.findById(id)
                .orElseThrow(() -> ODataErrorHelper.notFound("Supplier not found: " + id));
    }

    public long count() {
        return supplierRepository.count();
    }

    @Transactional
    public Supplier create(String name, String email, String phone, String address)
            throws ODataApplicationException {
        if (name == null || name.isBlank()) {
            throw ODataErrorHelper.badRequest("name is required");
        }
        return supplierRepository.save(
                Supplier.builder().name(name).email(email).phone(phone).address(address).build());
    }

    @Transactional
    public Supplier update(Long id, String name, String email, String phone, String address)
            throws ODataApplicationException {
        Supplier supplier = findById(id);
        supplier.update(name, email, phone, address);
        return supplierRepository.save(supplier);
    }

    @Transactional
    public Supplier patch(Long id, String name, String email, String phone, String address)
            throws ODataApplicationException {
        Supplier supplier = findById(id);
        String newName = name != null ? name : supplier.getName();
        String newEmail = email != null ? email : supplier.getEmail();
        String newPhone = phone != null ? phone : supplier.getPhone();
        String newAddress = address != null ? address : supplier.getAddress();
        supplier.update(newName, newEmail, newPhone, newAddress);
        return supplierRepository.save(supplier);
    }

    @Transactional
    public void delete(Long id) throws ODataApplicationException {
        findById(id);
        supplierRepository.deleteById(id);
    }
}
