package com.example.odata.data;

import com.example.odata.entity.Category;
import com.example.odata.entity.Product;
import com.example.odata.entity.Supplier;
import com.example.odata.repository.CategoryRepository;
import com.example.odata.repository.ProductRepository;
import com.example.odata.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;


@Component
@RequiredArgsConstructor
@Log4j2
public class DataInitializer implements CommandLineRunner {

    private final CategoryRepository categoryRepository;
    private final SupplierRepository supplierRepository;
    private final ProductRepository productRepository;

    @Override
    public void run(String... args) {
        log.info("=== Initializing seed data ===");

        // Categories
        Category electronics = categoryRepository.save(new Category("전자제품", "스마트폰, 노트북, 태블릿 등"));
        Category furniture   = categoryRepository.save(new Category("가구", "책상, 의자, 침대 등"));
        Category clothing    = categoryRepository.save(new Category("의류", "상의, 하의, 아우터 등"));

        // Suppliers
        Supplier samsung = supplierRepository.save(new Supplier("삼성전자", "contact@samsung.com", "02-1234-5678", "서울시 강남구 삼성로 1"));
        Supplier lg      = supplierRepository.save(new Supplier("LG전자",  "contact@lg.com",     "02-2345-6789", "서울시 영등포구 여의대로 128"));
        Supplier hanssem = supplierRepository.save(new Supplier("한샘",    "contact@hanssem.com","02-3456-7890", "서울시 마포구 월드컵북로 400"));

        // Named products (8개)
        saveProduct("갤럭시 S24",     "삼성 최신 스마트폰",          1200000, 4.8, electronics, samsung);
        saveProduct("LG 그램 17",     "초경량 노트북",                1800000, 4.6, electronics, lg);
        saveProduct("맥북 프로 M3",   "고성능 노트북",                2500000, 4.9, electronics, lg);
        saveProduct("무선 이어폰",    "노이즈 캔슬링 무선 이어폰",    250000,  4.3, electronics, samsung);
        saveProduct("태블릿 PC",      "10인치 안드로이드 태블릿",     550000,  4.4, electronics, samsung);
        saveProduct("스탠딩 책상",    "높이 조절 가능한 전동 책상",   450000,  4.5, furniture,   hanssem);
        saveProduct("에르고노믹 의자","인체공학 의자",                 680000,  4.7, furniture,   hanssem);
        saveProduct("울 코트",        "따뜻한 울 소재 코트",           320000,  4.2, clothing,    hanssem);

        // 페이징 테스트용 추가 상품 (17개 추가 → 총 25개)
        Category[] cats = {electronics, furniture, clothing};
        Supplier[] sups = {samsung, lg, hanssem};
        for (int i = 9; i <= 25; i++) {
            saveProduct(
                "상품 " + i,
                "테스트 상품 " + i + "번",
                10000 * i,
                3.0 + (i % 20) * 0.1,
                cats[i % 3],
                sups[i % 3]
            );
        }

        log.info("=== Seed data initialized: categories={}, suppliers={}, products={} ===",
            categoryRepository.count(),
            supplierRepository.count(),
            productRepository.count());
    }

    private void saveProduct(String name, String description, Integer price,
                             double rating, Category category, Supplier supplier) {
        Product product = Product.builder()
                .name(name)
                .description(description)
                .price(price)
                .rating(rating)
                .category(category)
                .supplier(supplier)
                .build();

        productRepository.save(product);
    }
}
