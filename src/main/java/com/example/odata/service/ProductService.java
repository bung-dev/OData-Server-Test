package com.example.odata.service;

import com.example.odata.entity.Category;
import com.example.odata.entity.Product;
import com.example.odata.entity.Supplier;
import com.example.odata.exception.ODataErrorHelper;
import com.example.odata.repository.CategoryRepository;
import com.example.odata.repository.ProductRepository;
import com.example.odata.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import org.apache.olingo.server.api.ODataApplicationException;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final SupplierRepository supplierRepository;

    public List<Product> findAll() {
        return productRepository.findAll();
    }

    public List<Product> findAll(Specification<Product> spec, Sort sort) {
        return productRepository.findAll(spec, sort);
    }

    public List<Product> findAllWithExpand(Specification<Product> spec, Sort sort, Set<String> expands) {
        List<Product> products = productRepository.findAll(spec, sort);
        products.forEach(p -> {
            if (expands.contains("Category") && p.getCategory() != null) {
                p.getCategory().getName();
            }
            if (expands.contains("Supplier") && p.getSupplier() != null) {
                p.getSupplier().getName();
            }
        });
        return products;
    }

    public Product findById(Long id) throws ODataApplicationException {
        return productRepository.findById(id)
                .orElseThrow(() -> ODataErrorHelper.notFound("Product not found: " + id));
    }

    public Product findByIdExpanded(Long id, Set<String> expands) throws ODataApplicationException {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> ODataErrorHelper.notFound("Product not found: " + id));
        if (expands.contains("Category") && product.getCategory() != null) {
            product.getCategory().getName();
        }
        if (expands.contains("Supplier") && product.getSupplier() != null) {
            product.getSupplier().getName();
        }
        return product;
    }

    public long count() {
        return productRepository.count();
    }

    @Transactional
    public Product create(String name, String description, Integer price, Double rating,
                          Long categoryId, Long supplierId) throws ODataApplicationException {
        if (name == null || name.isBlank()) {
            throw ODataErrorHelper.badRequest("name is required");
        }
        Category category = resolveCategory(categoryId);
        Supplier supplier = resolveSupplier(supplierId);
        Product product = Product.builder()
                .name(name).description(description).price(price).rating(rating)
                .category(category).supplier(supplier)
                .build();
        return productRepository.save(product);
    }

    @Transactional
    public Product update(Long id, String name, String description, Integer price, Double rating,
                          Long categoryId, Long supplierId) throws ODataApplicationException {
        Product product = findById(id);
        Category category = resolveCategory(categoryId);
        Supplier supplier = resolveSupplier(supplierId);
        product.update(name, description, price, rating, category, supplier);
        return productRepository.save(product);
    }

    @Transactional
    public Product patch(Long id, String name, String description, Integer price, Double rating,
                         Long categoryId, Long supplierId) throws ODataApplicationException {
        Product product = findById(id);
        Category category = categoryId != null ? resolveCategory(categoryId) : product.getCategory();
        Supplier supplier = supplierId != null ? resolveSupplier(supplierId) : product.getSupplier();
        String newName = name != null ? name : product.getName();
        String newDesc = description != null ? description : product.getDescription();
        Integer newPrice = price != null ? price : product.getPrice();
        Double newRating = rating != null ? rating : product.getRating();
        product.update(newName, newDesc, newPrice, newRating, category, supplier);
        return productRepository.save(product);
    }

    @Transactional
    public void delete(Long id) throws ODataApplicationException {
        findById(id);
        productRepository.deleteById(id);
    }

    private Category resolveCategory(Long categoryId) throws ODataApplicationException {
        if (categoryId == null) return null;
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> ODataErrorHelper.notFound("Category not found: " + categoryId));
    }

    private Supplier resolveSupplier(Long supplierId) throws ODataApplicationException {
        if (supplierId == null) return null;
        return supplierRepository.findById(supplierId)
                .orElseThrow(() -> ODataErrorHelper.notFound("Supplier not found: " + supplierId));
    }
}
