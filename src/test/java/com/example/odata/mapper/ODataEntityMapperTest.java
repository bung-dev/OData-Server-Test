package com.example.odata.mapper;

import com.example.odata.entity.Category;
import com.example.odata.entity.Product;
import com.example.odata.entity.Supplier;
import org.apache.olingo.commons.api.data.Entity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ODataEntityMapperTest {

    private ODataEntityMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new ODataEntityMapper();
    }

    @Test
    void toEntity_Product_모든필드매핑() {
        Category category = new Category("전자제품", "desc");
        Supplier supplier = Supplier.builder().name("삼성").build();
        Product product = Product.builder()
                .name("갤럭시 S24")
                .description("최신 스마트폰")
                .price(1200000)
                .rating(4.8)
                .category(category)
                .supplier(supplier)
                .build();

        Entity entity = mapper.toEntity(product);

        assertThat(entity.getProperty("Name").getValue()).isEqualTo("갤럭시 S24");
        assertThat(entity.getProperty("Description").getValue()).isEqualTo("최신 스마트폰");
        assertThat(entity.getProperty("Price").getValue()).isEqualTo(1200000);
        assertThat(entity.getProperty("Rating").getValue()).isEqualTo(4.8);
    }

    @Test
    void toEntity_Product_null필드_null값매핑() {
        Product product = Product.builder().name("테스트").build();

        Entity entity = mapper.toEntity(product);

        assertThat(entity.getProperty("Name").getValue()).isEqualTo("테스트");
        assertThat(entity.getProperty("Description").getValue()).isNull();
        assertThat(entity.getProperty("Price").getValue()).isNull();
        assertThat(entity.getProperty("CategoryId").getValue()).isNull();
        assertThat(entity.getProperty("SupplierId").getValue()).isNull();
    }

    @Test
    void toEntity_Category_모든필드매핑() {
        Category category = new Category("가구", "책상 의자 침대");

        Entity entity = mapper.toEntity(category);

        assertThat(entity.getProperty("Name").getValue()).isEqualTo("가구");
        assertThat(entity.getProperty("Description").getValue()).isEqualTo("책상 의자 침대");
    }

    @Test
    void toEntity_Supplier_모든필드매핑() {
        Supplier supplier = Supplier.builder()
                .name("삼성전자")
                .email("contact@samsung.com")
                .phone("02-1234-5678")
                .address("서울시 강남구")
                .build();

        Entity entity = mapper.toEntity(supplier);

        assertThat(entity.getProperty("Name").getValue()).isEqualTo("삼성전자");
        assertThat(entity.getProperty("Email").getValue()).isEqualTo("contact@samsung.com");
        assertThat(entity.getProperty("Phone").getValue()).isEqualTo("02-1234-5678");
        assertThat(entity.getProperty("Address").getValue()).isEqualTo("서울시 강남구");
    }

    @Test
    void toEntityWithExpand_Category포함() {
        Category category = new Category("전자제품", "desc");
        Supplier supplier = Supplier.builder().name("삼성").build();
        Product product = Product.builder()
                .name("노트북")
                .category(category)
                .supplier(supplier)
                .build();

        Entity entity = mapper.toEntityWithExpand(product, java.util.Set.of("Category"));

        assertThat(entity.getNavigationLink("Category")).isNotNull();
        assertThat(entity.getNavigationLink("Category").getInlineEntity()
                .getProperty("Name").getValue()).isEqualTo("전자제품");
    }

    @Test
    void toEntityWithExpand_Supplier포함() {
        Category category = new Category("전자제품", "desc");
        Supplier supplier = Supplier.builder().name("삼성전자").build();
        Product product = Product.builder()
                .name("노트북")
                .category(category)
                .supplier(supplier)
                .build();

        Entity entity = mapper.toEntityWithExpand(product, java.util.Set.of("Supplier"));

        assertThat(entity.getNavigationLink("Supplier")).isNotNull();
        assertThat(entity.getNavigationLink("Supplier").getInlineEntity()
                .getProperty("Name").getValue()).isEqualTo("삼성전자");
    }
}
