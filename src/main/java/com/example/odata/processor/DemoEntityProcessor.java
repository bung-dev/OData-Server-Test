package com.example.odata.processor;

import com.example.odata.edm.DemoEdmProvider;
import com.example.odata.entity.Category;
import com.example.odata.entity.Product;
import com.example.odata.entity.Supplier;
import com.example.odata.exception.ODataErrorHelper;
import com.example.odata.mapper.ODataEntityMapper;
import com.example.odata.service.CategoryService;
import com.example.odata.service.ProductService;
import com.example.odata.service.SupplierService;
import lombok.RequiredArgsConstructor;
import org.apache.olingo.commons.api.data.ContextURL;
import org.apache.olingo.commons.api.data.Entity;
import org.apache.olingo.commons.api.data.Property;
import org.apache.olingo.commons.api.edm.EdmEntitySet;
import org.apache.olingo.commons.api.edm.EdmEntityType;
import org.apache.olingo.commons.api.format.ContentType;
import org.apache.olingo.commons.api.http.HttpHeader;
import org.apache.olingo.commons.api.http.HttpMethod;
import org.apache.olingo.commons.api.http.HttpStatusCode;
import org.apache.olingo.server.api.*;
import org.apache.olingo.server.api.deserializer.DeserializerResult;
import org.apache.olingo.server.api.deserializer.ODataDeserializer;
import org.apache.olingo.server.api.processor.EntityProcessor;
import org.apache.olingo.server.api.serializer.EntitySerializerOptions;
import org.apache.olingo.server.api.serializer.ODataSerializer;
import org.apache.olingo.server.api.serializer.SerializerResult;
import org.apache.olingo.server.api.uri.UriInfo;
import org.apache.olingo.server.api.uri.UriParameter;
import org.apache.olingo.server.api.uri.UriResourceEntitySet;
import org.apache.olingo.server.api.uri.UriResourceNavigation;
import org.apache.olingo.server.api.uri.queryoption.ExpandItem;
import org.apache.olingo.server.api.uri.queryoption.ExpandOption;
import org.apache.olingo.server.api.uri.queryoption.SelectOption;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class DemoEntityProcessor implements EntityProcessor {

    private final ProductService productService;
    private final CategoryService categoryService;
    private final SupplierService supplierService;
    private final ODataEntityMapper mapper;

    private OData odata;
    private ServiceMetadata serviceMetadata;

    @Override
    public void init(OData odata, ServiceMetadata serviceMetadata) {
        this.odata = odata;
        this.serviceMetadata = serviceMetadata;
    }

    // -----------------------------------------------------------------------
    // READ
    // -----------------------------------------------------------------------

    @Override
    public void readEntity(ODataRequest request, ODataResponse response,
                           UriInfo uriInfo, ContentType responseFormat)
            throws ODataApplicationException, ODataLibraryException {

        UriResourceEntitySet uriResourceEntitySet =
                (UriResourceEntitySet) uriInfo.getUriResourceParts().get(0);
        EdmEntitySet edmEntitySet = uriResourceEntitySet.getEntitySet();
        List<UriParameter> keyPredicates = uriResourceEntitySet.getKeyPredicates();
        Long id = Long.parseLong(keyPredicates.get(0).getText());

        SelectOption selectOption = uriInfo.getSelectOption();
        ExpandOption expandOption = uriInfo.getExpandOption();

        Entity entity = findEntity(edmEntitySet, id, expandOption);

        ODataSerializer serializer = odata.createSerializer(responseFormat);
        EdmEntityType edmEntityType = edmEntitySet.getEntityType();

        String selectList = odata.createUriHelper()
                .buildContextURLSelectList(edmEntityType, expandOption, selectOption);

        EntitySerializerOptions opts = EntitySerializerOptions.with()
                .contextURL(ContextURL.with()
                        .entitySet(edmEntitySet)
                        .selectList(selectList)
                        .suffix(ContextURL.Suffix.ENTITY)
                        .build())
                .select(selectOption)
                .expand(expandOption)
                .build();

        SerializerResult serializerResult =
                serializer.entity(serviceMetadata, edmEntityType, entity, opts);

        response.setContent(serializerResult.getContent());
        response.setStatusCode(HttpStatusCode.OK.getStatusCode());
        response.setHeader(HttpHeader.CONTENT_TYPE, responseFormat.toContentTypeString());
    }

    private Entity findEntity(EdmEntitySet edmEntitySet, Long id, ExpandOption expandOption)
            throws ODataApplicationException {
        String name = edmEntitySet.getName();

        if (DemoEdmProvider.ES_PRODUCTS_NAME.equals(name)) {
            Set<String> expandNames = resolveExpandNames(expandOption);
            if (!expandNames.isEmpty()) {
                return mapper.toEntityWithExpand(productService.findByIdExpanded(id, expandNames), expandNames);
            }
            return mapper.toEntity(productService.findById(id));
        } else if (DemoEdmProvider.ES_CATEGORIES_NAME.equals(name)) {
            return mapper.toEntity(categoryService.findById(id));
        } else if (DemoEdmProvider.ES_SUPPLIERS_NAME.equals(name)) {
            return mapper.toEntity(supplierService.findById(id));
        }
        throw ODataErrorHelper.notFound("Unknown EntitySet: " + name);
    }

    private Set<String> resolveExpandNames(ExpandOption expandOption) throws ODataApplicationException {
        if (expandOption == null) return Collections.emptySet();
        Set<String> names = new LinkedHashSet<>();
        for (ExpandItem item : expandOption.getExpandItems()) {
            if (item.isStar()) {
                names.add("Category");
                names.add("Supplier");
                continue;
            }
            if (item.getExpandOption() != null && !item.getExpandOption().getExpandItems().isEmpty()) {
                throw ODataErrorHelper.badRequest("Nested $expand is not supported (max depth: 1)");
            }
            UriResourceNavigation navResource =
                    (UriResourceNavigation) item.getResourcePath().getUriResourceParts().get(0);
            names.add(navResource.getProperty().getName());
        }
        return names;
    }

    // -----------------------------------------------------------------------
    // CREATE
    // -----------------------------------------------------------------------

    @Override
    public void createEntity(ODataRequest request, ODataResponse response,
                             UriInfo uriInfo, ContentType requestFormat, ContentType responseFormat)
            throws ODataApplicationException, ODataLibraryException {

        UriResourceEntitySet uriResourceEntitySet =
                (UriResourceEntitySet) uriInfo.getUriResourceParts().get(0);
        EdmEntitySet edmEntitySet = uriResourceEntitySet.getEntitySet();
        EdmEntityType edmEntityType = edmEntitySet.getEntityType();
        String entitySetName = edmEntitySet.getName();

        ODataDeserializer deserializer = odata.createDeserializer(requestFormat);
        DeserializerResult deserResult = deserializer.entity(request.getBody(), edmEntityType);
        Entity requestEntity = deserResult.getEntity();

        Entity createdEntity;
        if (DemoEdmProvider.ES_PRODUCTS_NAME.equals(entitySetName)) {
            createdEntity = createProduct(requestEntity);
        } else if (DemoEdmProvider.ES_CATEGORIES_NAME.equals(entitySetName)) {
            createdEntity = createCategory(requestEntity);
        } else if (DemoEdmProvider.ES_SUPPLIERS_NAME.equals(entitySetName)) {
            createdEntity = createSupplier(requestEntity);
        } else {
            throw ODataErrorHelper.notFound("Unknown EntitySet: " + entitySetName);
        }

        ODataSerializer serializer = odata.createSerializer(responseFormat);
        EntitySerializerOptions opts = EntitySerializerOptions.with()
                .contextURL(ContextURL.with()
                        .entitySet(edmEntitySet)
                        .suffix(ContextURL.Suffix.ENTITY)
                        .build())
                .build();
        SerializerResult result = serializer.entity(serviceMetadata, edmEntityType, createdEntity, opts);

        response.setContent(result.getContent());
        response.setStatusCode(HttpStatusCode.CREATED.getStatusCode());
        response.setHeader(HttpHeader.CONTENT_TYPE, responseFormat.toContentTypeString());
        response.setHeader(HttpHeader.LOCATION, createdEntity.getId().toASCIIString());
    }

    private Entity createProduct(Entity req) throws ODataApplicationException {
        Product product = productService.create(
                getStringProp(req, "Name"),
                getStringProp(req, "Description"),
                getIntProp(req, "Price"),
                getDoubleProp(req, "Rating"),
                getLongProp(req, "CategoryId"),
                getLongProp(req, "SupplierId")
        );
        return mapper.toEntity(product);
    }

    private Entity createCategory(Entity req) throws ODataApplicationException {
        Category category = categoryService.create(
                getStringProp(req, "Name"),
                getStringProp(req, "Description")
        );
        return mapper.toEntity(category);
    }

    private Entity createSupplier(Entity req) throws ODataApplicationException {
        Supplier supplier = supplierService.create(
                getStringProp(req, "Name"),
                getStringProp(req, "Email"),
                getStringProp(req, "Phone"),
                getStringProp(req, "Address")
        );
        return mapper.toEntity(supplier);
    }

    // -----------------------------------------------------------------------
    // UPDATE (PUT / PATCH)
    // -----------------------------------------------------------------------

    @Override
    public void updateEntity(ODataRequest request, ODataResponse response,
                             UriInfo uriInfo, ContentType requestFormat, ContentType responseFormat)
            throws ODataApplicationException, ODataLibraryException {

        UriResourceEntitySet uriResourceEntitySet =
                (UriResourceEntitySet) uriInfo.getUriResourceParts().get(0);
        EdmEntitySet edmEntitySet = uriResourceEntitySet.getEntitySet();
        EdmEntityType edmEntityType = edmEntitySet.getEntityType();
        String entitySetName = edmEntitySet.getName();
        Long id = Long.parseLong(uriResourceEntitySet.getKeyPredicates().get(0).getText());

        boolean isPatch = HttpMethod.PATCH.equals(request.getMethod());

        ODataDeserializer deserializer = odata.createDeserializer(requestFormat);
        Entity requestEntity = deserializer.entity(request.getBody(), edmEntityType).getEntity();

        Entity updatedEntity;
        if (DemoEdmProvider.ES_PRODUCTS_NAME.equals(entitySetName)) {
            updatedEntity = isPatch ? patchProduct(id, requestEntity) : updateProduct(id, requestEntity);
        } else if (DemoEdmProvider.ES_CATEGORIES_NAME.equals(entitySetName)) {
            updatedEntity = isPatch ? patchCategory(id, requestEntity) : updateCategory(id, requestEntity);
        } else if (DemoEdmProvider.ES_SUPPLIERS_NAME.equals(entitySetName)) {
            updatedEntity = isPatch ? patchSupplier(id, requestEntity) : updateSupplier(id, requestEntity);
        } else {
            throw ODataErrorHelper.notFound("Unknown EntitySet: " + entitySetName);
        }

        ODataSerializer serializer = odata.createSerializer(responseFormat);
        EntitySerializerOptions opts = EntitySerializerOptions.with()
                .contextURL(ContextURL.with()
                        .entitySet(edmEntitySet)
                        .suffix(ContextURL.Suffix.ENTITY)
                        .build())
                .build();
        SerializerResult result = serializer.entity(serviceMetadata, edmEntityType, updatedEntity, opts);

        response.setContent(result.getContent());
        response.setStatusCode(HttpStatusCode.OK.getStatusCode());
        response.setHeader(HttpHeader.CONTENT_TYPE, responseFormat.toContentTypeString());
    }

    private Entity updateProduct(Long id, Entity req) throws ODataApplicationException {
        Product product = productService.update(id,
                getStringProp(req, "Name"),
                getStringProp(req, "Description"),
                getIntProp(req, "Price"),
                getDoubleProp(req, "Rating"),
                getLongProp(req, "CategoryId"),
                getLongProp(req, "SupplierId")
        );
        return mapper.toEntity(product);
    }

    private Entity patchProduct(Long id, Entity req) throws ODataApplicationException {
        Product product = productService.patch(id,
                getStringProp(req, "Name"),
                getStringProp(req, "Description"),
                getIntProp(req, "Price"),
                getDoubleProp(req, "Rating"),
                getLongProp(req, "CategoryId"),
                getLongProp(req, "SupplierId")
        );
        return mapper.toEntity(product);
    }

    private Entity updateCategory(Long id, Entity req) throws ODataApplicationException {
        Category category = categoryService.update(id,
                getStringProp(req, "Name"),
                getStringProp(req, "Description")
        );
        return mapper.toEntity(category);
    }

    private Entity patchCategory(Long id, Entity req) throws ODataApplicationException {
        Category category = categoryService.patch(id,
                getStringProp(req, "Name"),
                getStringProp(req, "Description")
        );
        return mapper.toEntity(category);
    }

    private Entity updateSupplier(Long id, Entity req) throws ODataApplicationException {
        Supplier supplier = supplierService.update(id,
                getStringProp(req, "Name"),
                getStringProp(req, "Email"),
                getStringProp(req, "Phone"),
                getStringProp(req, "Address")
        );
        return mapper.toEntity(supplier);
    }

    private Entity patchSupplier(Long id, Entity req) throws ODataApplicationException {
        Supplier supplier = supplierService.patch(id,
                getStringProp(req, "Name"),
                getStringProp(req, "Email"),
                getStringProp(req, "Phone"),
                getStringProp(req, "Address")
        );
        return mapper.toEntity(supplier);
    }

    // -----------------------------------------------------------------------
    // DELETE
    // -----------------------------------------------------------------------

    @Override
    public void deleteEntity(ODataRequest request, ODataResponse response, UriInfo uriInfo)
            throws ODataApplicationException, ODataLibraryException {

        UriResourceEntitySet uriResourceEntitySet =
                (UriResourceEntitySet) uriInfo.getUriResourceParts().get(0);
        EdmEntitySet edmEntitySet = uriResourceEntitySet.getEntitySet();
        String entitySetName = edmEntitySet.getName();
        Long id = Long.parseLong(uriResourceEntitySet.getKeyPredicates().get(0).getText());

        if (DemoEdmProvider.ES_PRODUCTS_NAME.equals(entitySetName)) {
            productService.delete(id);
        } else if (DemoEdmProvider.ES_CATEGORIES_NAME.equals(entitySetName)) {
            categoryService.delete(id);
        } else if (DemoEdmProvider.ES_SUPPLIERS_NAME.equals(entitySetName)) {
            supplierService.delete(id);
        } else {
            throw ODataErrorHelper.notFound("Unknown EntitySet: " + entitySetName);
        }

        response.setStatusCode(HttpStatusCode.NO_CONTENT.getStatusCode());
    }

    // -----------------------------------------------------------------------
    // Property extraction helpers
    // -----------------------------------------------------------------------

    private String getStringProp(Entity entity, String name) {
        Property p = entity.getProperty(name);
        return (p != null && p.getValue() != null) ? (String) p.getValue() : null;
    }

    private Integer getIntProp(Entity entity, String name) {
        Property p = entity.getProperty(name);
        return (p != null && p.getValue() != null) ? ((Number) p.getValue()).intValue() : null;
    }

    private Long getLongProp(Entity entity, String name) {
        Property p = entity.getProperty(name);
        return (p != null && p.getValue() != null) ? ((Number) p.getValue()).longValue() : null;
    }

    private Double getDoubleProp(Entity entity, String name) {
        Property p = entity.getProperty(name);
        return (p != null && p.getValue() != null) ? ((Number) p.getValue()).doubleValue() : null;
    }
}
