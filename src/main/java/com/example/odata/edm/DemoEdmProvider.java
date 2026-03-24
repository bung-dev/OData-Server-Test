package com.example.odata.edm;

import org.apache.olingo.commons.api.edm.EdmPrimitiveTypeKind;
import org.apache.olingo.commons.api.edm.FullQualifiedName;
import org.apache.olingo.commons.api.edm.provider.*;
import org.apache.olingo.commons.api.ex.ODataException;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Component
public class DemoEdmProvider extends CsdlAbstractEdmProvider {

    // Namespace & Container
    public static final String NAMESPACE = "OData.Demo";
    public static final String CONTAINER_NAME = "DemoContainer";
    public static final FullQualifiedName CONTAINER = new FullQualifiedName(NAMESPACE, CONTAINER_NAME);

    // EntityType names
    public static final String ET_PRODUCT_NAME = "Product";
    public static final FullQualifiedName ET_PRODUCT_FQN = new FullQualifiedName(NAMESPACE, ET_PRODUCT_NAME);

    public static final String ET_CATEGORY_NAME = "Category";
    public static final FullQualifiedName ET_CATEGORY_FQN = new FullQualifiedName(NAMESPACE, ET_CATEGORY_NAME);

    public static final String ET_SUPPLIER_NAME = "Supplier";
    public static final FullQualifiedName ET_SUPPLIER_FQN = new FullQualifiedName(NAMESPACE, ET_SUPPLIER_NAME);

    // EntitySet names
    public static final String ES_PRODUCTS_NAME = "Products";
    public static final String ES_CATEGORIES_NAME = "Categories";
    public static final String ES_SUPPLIERS_NAME = "Suppliers";

    @Override
    public CsdlEntityType getEntityType(FullQualifiedName entityTypeName) throws ODataException {
        if (ET_PRODUCT_FQN.equals(entityTypeName)) {
            return buildProductEntityType();
        } else if (ET_CATEGORY_FQN.equals(entityTypeName)) {
            return buildCategoryEntityType();
        } else if (ET_SUPPLIER_FQN.equals(entityTypeName)) {
            return buildSupplierEntityType();
        }
        return null;
    }

    private CsdlEntityType buildProductEntityType() {
        List<CsdlProperty> props = new ArrayList<>();
        props.add(new CsdlProperty().setName("Id").setType(EdmPrimitiveTypeKind.Int64.getFullQualifiedName()).setNullable(false));
        props.add(new CsdlProperty().setName("Name").setType(EdmPrimitiveTypeKind.String.getFullQualifiedName()).setNullable(false));
        props.add(new CsdlProperty().setName("Description").setType(EdmPrimitiveTypeKind.String.getFullQualifiedName()));
        props.add(new CsdlProperty().setName("Price").setType(EdmPrimitiveTypeKind.Int32.getFullQualifiedName()));
        props.add(new CsdlProperty().setName("Rating").setType(EdmPrimitiveTypeKind.Double.getFullQualifiedName()));
        props.add(new CsdlProperty().setName("CategoryId").setType(EdmPrimitiveTypeKind.Int64.getFullQualifiedName()));
        props.add(new CsdlProperty().setName("SupplierId").setType(EdmPrimitiveTypeKind.Int64.getFullQualifiedName()));
        props.add(new CsdlProperty().setName("CreatedAt").setType(EdmPrimitiveTypeKind.DateTimeOffset.getFullQualifiedName()));
        props.add(new CsdlProperty().setName("UpdatedAt").setType(EdmPrimitiveTypeKind.DateTimeOffset.getFullQualifiedName()));

        CsdlNavigationProperty navCategory = new CsdlNavigationProperty()
                .setName("Category").setType(ET_CATEGORY_FQN).setNullable(true);
        CsdlNavigationProperty navSupplier = new CsdlNavigationProperty()
                .setName("Supplier").setType(ET_SUPPLIER_FQN).setNullable(true);

        CsdlEntityType et = new CsdlEntityType();
        et.setName(ET_PRODUCT_NAME);
        et.setProperties(props);
        et.setKey(Collections.singletonList(new CsdlPropertyRef().setName("Id")));
        et.setNavigationProperties(Arrays.asList(navCategory, navSupplier));
        return et;
    }

    private CsdlEntityType buildCategoryEntityType() {
        List<CsdlProperty> props = new ArrayList<>();
        props.add(new CsdlProperty().setName("Id").setType(EdmPrimitiveTypeKind.Int64.getFullQualifiedName()).setNullable(false));
        props.add(new CsdlProperty().setName("Name").setType(EdmPrimitiveTypeKind.String.getFullQualifiedName()).setNullable(false));
        props.add(new CsdlProperty().setName("Description").setType(EdmPrimitiveTypeKind.String.getFullQualifiedName()));

        CsdlNavigationProperty navProducts = new CsdlNavigationProperty()
                .setName("Products").setType(ET_PRODUCT_FQN).setCollection(true).setNullable(false);

        CsdlEntityType et = new CsdlEntityType();
        et.setName(ET_CATEGORY_NAME);
        et.setProperties(props);
        et.setKey(Collections.singletonList(new CsdlPropertyRef().setName("Id")));
        et.setNavigationProperties(Collections.singletonList(navProducts));
        return et;
    }

    private CsdlEntityType buildSupplierEntityType() {
        List<CsdlProperty> props = new ArrayList<>();
        props.add(new CsdlProperty().setName("Id").setType(EdmPrimitiveTypeKind.Int64.getFullQualifiedName()).setNullable(false));
        props.add(new CsdlProperty().setName("Name").setType(EdmPrimitiveTypeKind.String.getFullQualifiedName()).setNullable(false));
        props.add(new CsdlProperty().setName("Email").setType(EdmPrimitiveTypeKind.String.getFullQualifiedName()));
        props.add(new CsdlProperty().setName("Phone").setType(EdmPrimitiveTypeKind.String.getFullQualifiedName()));
        props.add(new CsdlProperty().setName("Address").setType(EdmPrimitiveTypeKind.String.getFullQualifiedName()));

        CsdlNavigationProperty navProducts = new CsdlNavigationProperty()
                .setName("Products").setType(ET_PRODUCT_FQN).setCollection(true).setNullable(false);

        CsdlEntityType et = new CsdlEntityType();
        et.setName(ET_SUPPLIER_NAME);
        et.setProperties(props);
        et.setKey(Collections.singletonList(new CsdlPropertyRef().setName("Id")));
        et.setNavigationProperties(Collections.singletonList(navProducts));
        return et;
    }

    @Override
    public CsdlEntitySet getEntitySet(FullQualifiedName entityContainer, String entitySetName) throws ODataException {
        if (!CONTAINER.equals(entityContainer)) return null;

        if (ES_PRODUCTS_NAME.equals(entitySetName)) {
            CsdlEntitySet es = new CsdlEntitySet().setName(ES_PRODUCTS_NAME).setType(ET_PRODUCT_FQN);
            es.setNavigationPropertyBindings(Arrays.asList(
                    new CsdlNavigationPropertyBinding().setPath("Category").setTarget(ES_CATEGORIES_NAME),
                    new CsdlNavigationPropertyBinding().setPath("Supplier").setTarget(ES_SUPPLIERS_NAME)
            ));
            return es;
        } else if (ES_CATEGORIES_NAME.equals(entitySetName)) {
            CsdlEntitySet es = new CsdlEntitySet().setName(ES_CATEGORIES_NAME).setType(ET_CATEGORY_FQN);
            es.setNavigationPropertyBindings(Collections.singletonList(
                    new CsdlNavigationPropertyBinding().setPath("Products").setTarget(ES_PRODUCTS_NAME)
            ));
            return es;
        } else if (ES_SUPPLIERS_NAME.equals(entitySetName)) {
            CsdlEntitySet es = new CsdlEntitySet().setName(ES_SUPPLIERS_NAME).setType(ET_SUPPLIER_FQN);
            es.setNavigationPropertyBindings(Collections.singletonList(
                    new CsdlNavigationPropertyBinding().setPath("Products").setTarget(ES_PRODUCTS_NAME)
            ));
            return es;
        }
        return null;
    }

    @Override
    public CsdlEntityContainer getEntityContainer() throws ODataException {
        List<CsdlEntitySet> entitySets = new ArrayList<>();
        entitySets.add(getEntitySet(CONTAINER, ES_PRODUCTS_NAME));
        entitySets.add(getEntitySet(CONTAINER, ES_CATEGORIES_NAME));
        entitySets.add(getEntitySet(CONTAINER, ES_SUPPLIERS_NAME));

        return new CsdlEntityContainer()
                .setName(CONTAINER_NAME)
                .setEntitySets(entitySets);
    }

    @Override
    public List<CsdlSchema> getSchemas() throws ODataException {
        List<CsdlEntityType> entityTypes = new ArrayList<>();
        entityTypes.add(getEntityType(ET_PRODUCT_FQN));
        entityTypes.add(getEntityType(ET_CATEGORY_FQN));
        entityTypes.add(getEntityType(ET_SUPPLIER_FQN));

        CsdlSchema schema = new CsdlSchema()
                .setNamespace(NAMESPACE)
                .setEntityTypes(entityTypes)
                .setEntityContainer(getEntityContainer());

        return Collections.singletonList(schema);
    }

    @Override
    public CsdlEntityContainerInfo getEntityContainerInfo(FullQualifiedName entityContainerName) throws ODataException {
        if (entityContainerName == null || CONTAINER.equals(entityContainerName)) {
            return new CsdlEntityContainerInfo().setContainerName(CONTAINER);
        }
        return null;
    }
}
