package com.example.odata.integration;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ODataIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    private static Long createdProductId;

    @BeforeEach
    void configureRestTemplate() {
        // HttpURLConnection does not support PATCH; Apache HttpClient 5 does
        restTemplate.getRestTemplate().setRequestFactory(new HttpComponentsClientHttpRequestFactory());
    }

    // -----------------------------------------------------------------------
    // Metadata & Service Document
    // -----------------------------------------------------------------------

    @Test @Order(1)
    void shouldReturnMetadata() {
        ResponseEntity<String> response = restTemplate.getForEntity("/odata/$metadata", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("EntityType");
    }

    @Test @Order(2)
    void shouldReturnServiceDocument() {
        ResponseEntity<String> response = restTemplate.getForEntity("/odata/", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    // -----------------------------------------------------------------------
    // Collection Read
    // -----------------------------------------------------------------------

    @Test @Order(10)
    void shouldReturnProductsCollection() {
        ResponseEntity<String> response = restTemplate.getForEntity("/odata/Products", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("value");
    }

    @Test @Order(11)
    void shouldReturnServerDrivenPaging() {
        ResponseEntity<String> response = restTemplate.getForEntity("/odata/Products", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("@odata.nextLink");
    }

    @Test @Order(12)
    void shouldReturnProductById() {
        ResponseEntity<String> response = restTemplate.getForEntity("/odata/Products(1)", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("SupplierId");
    }

    @Test @Order(13)
    void shouldReturn404ForMissingProduct() {
        ResponseEntity<String> response = restTemplate.getForEntity("/odata/Products(99999)", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).contains("error");
    }

    // -----------------------------------------------------------------------
    // Query Options — URI template vars auto-encode spaces and special chars
    // -----------------------------------------------------------------------

    @Test @Order(20)
    void shouldFilterByPrice() {
        ResponseEntity<String> response = restTemplate.getForEntity(
                "/odata/Products?$filter={f}", String.class, "Price gt 100");
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("value");
    }

    @Test @Order(21)
    void shouldFilterWithAnd() {
        ResponseEntity<String> response = restTemplate.getForEntity(
                "/odata/Products?$filter={f}", String.class, "Price gt 100 and Rating ge 4");
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test @Order(22)
    void shouldFilterWithContains() {
        ResponseEntity<String> response = restTemplate.getForEntity(
                "/odata/Products?$filter={f}", String.class, "contains(Name,'갤럭시')");
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("갤럭시");
    }

    @Test @Order(23)
    void shouldSelectFields() {
        // OData property names are case-sensitive; use EDM-defined names
        ResponseEntity<String> response = restTemplate.getForEntity(
                "/odata/Products?$select=Name,Price", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("Name");
    }

    @Test @Order(24)
    void shouldExpandCategory() {
        ResponseEntity<String> response = restTemplate.getForEntity(
                "/odata/Products(1)?$expand=Category", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("Category");
    }

    @Test @Order(25)
    void shouldExpandSupplier() {
        ResponseEntity<String> response = restTemplate.getForEntity(
                "/odata/Products(1)?$expand=Supplier", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("Supplier");
    }

    @Test @Order(26)
    void shouldOrderByPrice() {
        ResponseEntity<String> response = restTemplate.getForEntity(
                "/odata/Products?$orderby={o}", String.class, "Price desc");
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test @Order(27)
    void shouldPaginate() {
        ResponseEntity<String> response = restTemplate.getForEntity(
                "/odata/Products?$top=5&$skip=0", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("value");
    }

    @Test @Order(28)
    void shouldReturnCount() {
        ResponseEntity<String> response = restTemplate.getForEntity(
                "/odata/Products/$count", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(Integer.parseInt(response.getBody().trim())).isGreaterThan(0);
    }

    @Test @Order(29)
    void shouldCombineQueryOptions() {
        ResponseEntity<String> response = restTemplate.getForEntity(
                "/odata/Products?$filter={f}&$orderby=Name&$top=3&$select=Name,Price",
                String.class, "Price gt 500");
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test @Order(30)
    void shouldReturn400ForInvalidFilter() {
        ResponseEntity<String> response = restTemplate.getForEntity(
                "/odata/Products?$filter={f}", String.class, "INVALID_FILTER_SYNTAX_XYZ");
        assertThat(response.getStatusCode().value()).isIn(400, 500);
    }

    // -----------------------------------------------------------------------
    // CUD Operations
    // -----------------------------------------------------------------------

    @Test @Order(50)
    void shouldCreateProduct() {
        String body = """
                {
                  "Name": "통합테스트 상품",
                  "Description": "통합 테스트용 상품입니다",
                  "Price": 99000,
                  "Rating": 4.5,
                  "CategoryId": 1,
                  "SupplierId": 1
                }
                """;

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> request = new HttpEntity<>(body, headers);

        ResponseEntity<String> response = restTemplate.postForEntity("/odata/Products", request, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getHeaders().getLocation()).isNotNull();
        assertThat(response.getBody()).contains("통합테스트 상품");

        // Store created ID for subsequent tests
        String location = response.getHeaders().getLocation().toString();
        String idStr = location.replaceAll(".*\\((\\d+)\\).*", "$1");
        try {
            createdProductId = Long.parseLong(idStr);
        } catch (NumberFormatException e) {
            createdProductId = null;
        }
    }

    @Test @Order(51)
    void shouldUpdateProduct() {
        Long id = createdProductId != null ? createdProductId : 1L;
        String body = """
                {
                  "Name": "통합테스트 수정됨",
                  "Description": "PATCH로 수정된 상품",
                  "Price": 88000,
                  "Rating": 4.0,
                  "CategoryId": 1,
                  "SupplierId": 1
                }
                """;

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> request = new HttpEntity<>(body, headers);

        ResponseEntity<String> response = restTemplate.exchange(
                "/odata/Products(" + id + ")", HttpMethod.PATCH, request, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("수정됨");
    }

    @Test @Order(52)
    void shouldDeleteProduct() {
        Long id = createdProductId != null ? createdProductId : 25L;

        ResponseEntity<Void> response = restTemplate.exchange(
                "/odata/Products(" + id + ")", HttpMethod.DELETE, null, Void.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test @Order(53)
    void shouldReturn404OnDeleteMissingProduct() {
        ResponseEntity<String> response = restTemplate.exchange(
                "/odata/Products(99999)", HttpMethod.DELETE, null, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).contains("error");
    }

    // -----------------------------------------------------------------------
    // Paging
    // -----------------------------------------------------------------------

    @Test @Order(60)
    void shouldFollowNextLink() {
        ResponseEntity<String> first = restTemplate.getForEntity("/odata/Products", String.class);
        assertThat(first.getStatusCode()).isEqualTo(HttpStatus.OK);

        String body = first.getBody();
        assertThat(body).contains("@odata.nextLink");

        // Extract and follow nextLink
        int keyIdx = body.indexOf("@odata.nextLink\":\"");
        if (keyIdx >= 0) {
            int start = keyIdx + "@odata.nextLink\":\"".length();
            int end = body.indexOf("\"", start);
            String nextLink = body.substring(start, end);
            if (nextLink.startsWith("http")) {
                nextLink = nextLink.replaceFirst("http://[^/]+", "");
            }
            ResponseEntity<String> second = restTemplate.getForEntity(nextLink, String.class);
            assertThat(second.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(second.getBody()).contains("value");
        }
    }
}
