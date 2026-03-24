package com.example.odata.mapper;

import com.example.odata.edm.DemoEdmProvider;
import com.example.odata.entity.Category;
import com.example.odata.entity.Product;
import com.example.odata.entity.Supplier;
import org.apache.olingo.commons.api.data.Entity;
import org.apache.olingo.commons.api.data.Link;
import org.apache.olingo.commons.api.data.Property;
import org.apache.olingo.commons.api.data.ValueType;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URISyntaxException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Set;

@Component
public class ODataEntityMapper {

    public Entity toEntity(Product product) {
        Entity entity = new Entity();
        entity.addProperty(new Property(null, "Id", ValueType.PRIMITIVE, product.getId()));
        entity.addProperty(new Property(null, "Name", ValueType.PRIMITIVE, product.getName()));
        entity.addProperty(new Property(null, "Description", ValueType.PRIMITIVE, product.getDescription()));
        entity.addProperty(new Property(null, "Price", ValueType.PRIMITIVE, product.getPrice()));
        entity.addProperty(new Property(null, "Rating", ValueType.PRIMITIVE, product.getRating()));
        entity.addProperty(new Property(null, "CategoryId", ValueType.PRIMITIVE,
                product.getCategory() != null ? product.getCategory().getId() : null));
        entity.addProperty(new Property(null, "SupplierId", ValueType.PRIMITIVE,
                product.getSupplier() != null ? product.getSupplier().getId() : null));
        entity.addProperty(new Property(null, "CreatedAt", ValueType.PRIMITIVE,
                toTimestamp(product.getCreatedAt())));
        entity.addProperty(new Property(null, "UpdatedAt", ValueType.PRIMITIVE,
                toTimestamp(product.getUpdatedAt())));
        entity.setId(createId(DemoEdmProvider.ES_PRODUCTS_NAME, product.getId()));
        return entity;
    }

    public Entity toEntityWithExpand(Product product, Set<String> expandNames) {
        Entity entity = toEntity(product);
        if (expandNames.contains("Category") && product.getCategory() != null) {
            Link link = new Link();
            link.setTitle("Category");
            link.setInlineEntity(toEntity(product.getCategory()));
            entity.getNavigationLinks().add(link);
        }
        if (expandNames.contains("Supplier") && product.getSupplier() != null) {
            Link link = new Link();
            link.setTitle("Supplier");
            link.setInlineEntity(toEntity(product.getSupplier()));
            entity.getNavigationLinks().add(link);
        }
        return entity;
    }

    public Entity toEntity(Category category) {
        Entity entity = new Entity();
        entity.addProperty(new Property(null, "Id", ValueType.PRIMITIVE, category.getId()));
        entity.addProperty(new Property(null, "Name", ValueType.PRIMITIVE, category.getName()));
        entity.addProperty(new Property(null, "Description", ValueType.PRIMITIVE, category.getDescription()));
        entity.setId(createId(DemoEdmProvider.ES_CATEGORIES_NAME, category.getId()));
        return entity;
    }

    public Entity toEntity(Supplier supplier) {
        Entity entity = new Entity();
        entity.addProperty(new Property(null, "Id", ValueType.PRIMITIVE, supplier.getId()));
        entity.addProperty(new Property(null, "Name", ValueType.PRIMITIVE, supplier.getName()));
        entity.addProperty(new Property(null, "Email", ValueType.PRIMITIVE, supplier.getEmail()));
        entity.addProperty(new Property(null, "Phone", ValueType.PRIMITIVE, supplier.getPhone()));
        entity.addProperty(new Property(null, "Address", ValueType.PRIMITIVE, supplier.getAddress()));
        entity.setId(createId(DemoEdmProvider.ES_SUPPLIERS_NAME, supplier.getId()));
        return entity;
    }

    private Timestamp toTimestamp(LocalDateTime ldt) {
        return ldt != null ? Timestamp.valueOf(ldt) : null;
    }

    private URI createId(String entitySetName, Long id) {
        try {
            return new URI(entitySetName + "(" + id + ")");
        } catch (URISyntaxException e) {
            throw new RuntimeException("Unable to create entity id for: " + entitySetName + "(" + id + ")", e);
        }
    }
}
