package com.example.odata.processor;

import com.example.odata.edm.DemoEdmProvider;
import com.example.odata.entity.Product;
import com.example.odata.exception.ODataErrorHelper;
import com.example.odata.filter.FilterExpressionVisitor;
import com.example.odata.mapper.ODataEntityMapper;
import com.example.odata.service.CategoryService;
import com.example.odata.service.ProductService;
import com.example.odata.service.SupplierService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.apache.olingo.commons.api.data.ContextURL;
import org.apache.olingo.commons.api.data.EntityCollection;
import org.apache.olingo.commons.api.edm.EdmEntitySet;
import org.apache.olingo.commons.api.edm.EdmEntityType;
import org.apache.olingo.commons.api.format.ContentType;
import org.apache.olingo.commons.api.http.HttpHeader;
import org.apache.olingo.commons.api.http.HttpStatusCode;
import org.apache.olingo.server.api.*;
import org.apache.olingo.server.api.processor.CountEntityCollectionProcessor;
import org.apache.olingo.server.api.processor.EntityCollectionProcessor;
import org.apache.olingo.server.api.serializer.EntityCollectionSerializerOptions;
import org.apache.olingo.server.api.serializer.ODataSerializer;
import org.apache.olingo.server.api.serializer.SerializerResult;
import org.apache.olingo.server.api.uri.UriInfo;
import org.apache.olingo.server.api.uri.UriResourceEntitySet;
import org.apache.olingo.server.api.uri.UriResourceNavigation;
import org.apache.olingo.server.api.uri.UriResourceProperty;
import org.apache.olingo.server.api.uri.queryoption.*;
import org.apache.olingo.server.api.uri.queryoption.expression.ExpressionVisitException;
import org.apache.olingo.server.api.uri.queryoption.expression.Member;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class DemoEntityCollectionProcessor implements EntityCollectionProcessor, CountEntityCollectionProcessor {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;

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

    @Override
    public void readEntityCollection(ODataRequest request, ODataResponse response,
                                     UriInfo uriInfo, ContentType responseFormat)
            throws ODataApplicationException, ODataLibraryException {

        UriResourceEntitySet uriResourceEntitySet =
                (UriResourceEntitySet) uriInfo.getUriResourceParts().get(0);
        EdmEntitySet edmEntitySet = uriResourceEntitySet.getEntitySet();
        EdmEntityType edmEntityType = edmEntitySet.getEntityType();
        String entitySetName = edmEntitySet.getName();

        SelectOption selectOption = uriInfo.getSelectOption();
        ExpandOption expandOption = uriInfo.getExpandOption();
        FilterOption filterOption = uriInfo.getFilterOption();
        OrderByOption orderByOption = uriInfo.getOrderByOption();
        TopOption topOption = uriInfo.getTopOption();
        SkipOption skipOption = uriInfo.getSkipOption();
        CountOption countOption = uriInfo.getCountOption();

        EntityCollection entityCollection;
        if (DemoEdmProvider.ES_PRODUCTS_NAME.equals(entitySetName)) {
            entityCollection = buildProductCollection(
                    filterOption, orderByOption, topOption, skipOption,
                    countOption, expandOption, request);
        } else if (DemoEdmProvider.ES_CATEGORIES_NAME.equals(entitySetName)) {
            entityCollection = new EntityCollection();
            categoryService.findAll().forEach(c -> entityCollection.getEntities().add(mapper.toEntity(c)));
        } else if (DemoEdmProvider.ES_SUPPLIERS_NAME.equals(entitySetName)) {
            entityCollection = new EntityCollection();
            supplierService.findAll().forEach(s -> entityCollection.getEntities().add(mapper.toEntity(s)));
        } else {
            throw ODataErrorHelper.notFound("Unknown EntitySet: " + entitySetName);
        }

        String selectList = odata.createUriHelper()
                .buildContextURLSelectList(edmEntityType, expandOption, selectOption);
        ContextURL contextURL = ContextURL.with()
                .entitySet(edmEntitySet)
                .selectList(selectList)
                .build();

        EntityCollectionSerializerOptions opts = EntityCollectionSerializerOptions.with()
                .contextURL(contextURL)
                .count(countOption)
                .select(selectOption)
                .expand(expandOption)
                .build();

        ODataSerializer serializer = odata.createSerializer(responseFormat);
        SerializerResult serializerResult =
                serializer.entityCollection(serviceMetadata, edmEntityType, entityCollection, opts);

        response.setContent(serializerResult.getContent());
        response.setStatusCode(HttpStatusCode.OK.getStatusCode());
        response.setHeader(HttpHeader.CONTENT_TYPE, responseFormat.toContentTypeString());
    }

    // -----------------------------------------------------------------------
    // Products: full query option support
    // -----------------------------------------------------------------------

    private EntityCollection buildProductCollection(
            FilterOption filterOption, OrderByOption orderByOption,
            TopOption topOption, SkipOption skipOption,
            CountOption countOption, ExpandOption expandOption,
            ODataRequest request) throws ODataApplicationException {

        Specification<Product> spec = buildSpecification(filterOption);
        Sort sort = buildSort(orderByOption);
        Set<String> expandNames = resolveExpandNames(expandOption);

        List<Product> products;
        try {
            if (!expandNames.isEmpty()) {
                products = productService.findAllWithExpand(spec, sort, expandNames);
            } else {
                products = productService.findAll(spec, sort);
            }
        } catch (IllegalStateException e) {
            Throwable cause = e.getCause();
            if (cause instanceof ODataApplicationException) {
                throw (ODataApplicationException) cause;
            }
            throw ODataErrorHelper.badRequest("Invalid $filter expression: " + e.getMessage());
        }

        int totalCount = products.size();
        int skipValue = skipOption != null ? skipOption.getValue() : 0;
        int pageSize = topOption != null ? Math.min(topOption.getValue(), MAX_PAGE_SIZE) : DEFAULT_PAGE_SIZE;
        int startIndex = Math.min(skipValue, totalCount);
        int endIndex = Math.min(startIndex + pageSize, totalCount);

        List<Product> page = products.subList(startIndex, endIndex);

        EntityCollection collection = new EntityCollection();
        for (Product p : page) {
            collection.getEntities().add(
                    expandNames.isEmpty() ? mapper.toEntity(p) : mapper.toEntityWithExpand(p, expandNames)
            );
        }

        if (countOption != null && countOption.getValue()) {
            collection.setCount(totalCount);
        }

        if (endIndex < totalCount) {
            collection.setNext(URI.create(buildNextLink(request, endIndex)));
        }

        return collection;
    }

    // -----------------------------------------------------------------------
    // $filter → JPA Specification
    // -----------------------------------------------------------------------

    private Specification<Product> buildSpecification(FilterOption filterOption) {
        if (filterOption == null) return null;
        return (root, query, cb) -> {
            try {
                FilterExpressionVisitor visitor = new FilterExpressionVisitor(root, cb);
                Object result = filterOption.getExpression().accept(visitor);
                if (result instanceof Predicate) {
                    return (Predicate) result;
                }
                return cb.conjunction();
            } catch (ExpressionVisitException | ODataApplicationException e) {
                throw new IllegalStateException("Filter evaluation failed: " + e.getMessage(), e);
            }
        };
    }

    // -----------------------------------------------------------------------
    // $orderby → JPA Sort
    // -----------------------------------------------------------------------

    private Sort buildSort(OrderByOption orderByOption) throws ODataApplicationException {
        if (orderByOption == null || orderByOption.getOrders().isEmpty()) {
            return Sort.unsorted();
        }
        List<Sort.Order> orders = new ArrayList<>();
        for (OrderByItem item : orderByOption.getOrders()) {
            if (!(item.getExpression() instanceof Member)) {
                throw ODataErrorHelper.badRequest("$orderby only supports simple property references");
            }
            Member member = (Member) item.getExpression();
            UriResourceProperty prop =
                    (UriResourceProperty) member.getResourcePath().getUriResourceParts().get(0);
            String fieldName = toCamelCase(prop.getProperty().getName());
            orders.add(item.isDescending() ? Sort.Order.desc(fieldName) : Sort.Order.asc(fieldName));
        }
        return Sort.by(orders);
    }

    // -----------------------------------------------------------------------
    // $expand → navigation property names
    // -----------------------------------------------------------------------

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
    // Server-driven paging: nextLink
    // -----------------------------------------------------------------------

    private String buildNextLink(ODataRequest request, int nextSkip) {
        String baseUrl = request.getRawBaseUri() + request.getRawODataPath();
        String rawQuery = request.getRawQueryPath();

        if (rawQuery == null || rawQuery.isEmpty()) {
            return baseUrl + "?$skip=" + nextSkip;
        }
        String cleaned = Arrays.stream(rawQuery.split("&"))
                .filter(p -> !p.startsWith("$skip="))
                .collect(Collectors.joining("&"));
        return baseUrl + "?" + (cleaned.isEmpty() ? "" : cleaned + "&") + "$skip=" + nextSkip;
    }

    // -----------------------------------------------------------------------
    // $count path: GET /odata/Products/$count
    // -----------------------------------------------------------------------

    @Override
    public void countEntityCollection(ODataRequest request, ODataResponse response, UriInfo uriInfo)
            throws ODataApplicationException, ODataLibraryException {

        UriResourceEntitySet uriResourceEntitySet =
                (UriResourceEntitySet) uriInfo.getUriResourceParts().get(0);
        String entitySetName = uriResourceEntitySet.getEntitySet().getName();

        long count;
        if (DemoEdmProvider.ES_PRODUCTS_NAME.equals(entitySetName)) {
            count = productService.count();
        } else if (DemoEdmProvider.ES_CATEGORIES_NAME.equals(entitySetName)) {
            count = categoryService.count();
        } else if (DemoEdmProvider.ES_SUPPLIERS_NAME.equals(entitySetName)) {
            count = supplierService.count();
        } else {
            throw ODataErrorHelper.notFound("Unknown EntitySet: " + entitySetName);
        }

        byte[] bytes = String.valueOf(count).getBytes(StandardCharsets.UTF_8);
        response.setContent(new ByteArrayInputStream(bytes));
        response.setStatusCode(HttpStatusCode.OK.getStatusCode());
        response.setHeader(HttpHeader.CONTENT_TYPE, ContentType.TEXT_PLAIN.toContentTypeString());
    }

    private String toCamelCase(String name) {
        if (name == null || name.isEmpty()) return name;
        return Character.toLowerCase(name.charAt(0)) + name.substring(1);
    }
}
