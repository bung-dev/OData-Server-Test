package com.example.odata.service;

import com.example.odata.entity.Category;
import com.example.odata.exception.ODataErrorHelper;
import com.example.odata.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.apache.olingo.server.api.ODataApplicationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public List<Category> findAll() {
        return categoryRepository.findAll();
    }

    public Category findById(Long id) throws ODataApplicationException {
        return categoryRepository.findById(id)
                .orElseThrow(() -> ODataErrorHelper.notFound("Category not found: " + id));
    }

    public long count() {
        return categoryRepository.count();
    }

    @Transactional
    public Category create(String name, String description) throws ODataApplicationException {
        if (name == null || name.isBlank()) {
            throw ODataErrorHelper.badRequest("name is required");
        }
        return categoryRepository.save(new Category(name, description));
    }

    @Transactional
    public Category update(Long id, String name, String description) throws ODataApplicationException {
        Category category = findById(id);
        category.update(name, description);
        return categoryRepository.save(category);
    }

    @Transactional
    public Category patch(Long id, String name, String description) throws ODataApplicationException {
        Category category = findById(id);
        String newName = name != null ? name : category.getName();
        String newDesc = description != null ? description : category.getDescription();
        category.update(newName, newDesc);
        return categoryRepository.save(category);
    }

    @Transactional
    public void delete(Long id) throws ODataApplicationException {
        findById(id);
        categoryRepository.deleteById(id);
    }
}
