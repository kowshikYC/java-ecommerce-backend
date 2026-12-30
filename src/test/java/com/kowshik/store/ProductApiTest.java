package com.kowshik.store;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

@SpringBootTest(webEnvironment = RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:productapitest", "store.catalog-source=SNAPSHOT"
})
class ProductApiTest {
    private static final HttpClient CLIENT = HttpClient.newHttpClient();
    private static final String PRODUCT = """
            {"id":1, "title":"Notebook", "price":12.50, "description":"Dot grid paper",
             "category":"stationery", "image":"https://example.com/book.png",
             "rating":{"rate":4.5,"count":7}}
            """;

    @LocalServerPort int port;
    @Autowired ObjectMapper mapper;

    @Test
    void listsTheSeedCatalogInIdOrder() throws Exception {
        JsonNode products = get("");
        assertTrue(products.isArray());
        assertEquals(20, products.size());
        for (int i = 0; i < products.size(); i++) {
            assertEquals(i + 1, products.get(i).get("id").asInt());
        }
        assertEquals(109.95, products.at("/0/price").asDouble());
        assertEquals(120, products.at("/0/rating/count").asInt());
    }

    @Test
    void pagesAreZeroBasedAndRespectSizeAndDefaults() throws Exception {
        JsonNode first = get("?size=7");
        assertEquals(0, first.get("number").asInt());
        assertEquals(7, first.get("size").asInt());
        assertEquals(7, first.get("content").size());
        assertEquals(20, first.get("totalElements").asInt());
        assertEquals(3, first.get("totalPages").asInt());
        assertTrue(first.get("first").asBoolean());
        assertFalse(first.get("last").asBoolean());

        JsonNode last = get("?page=2&size=7");
        assertEquals(6, last.get("content").size());
        assertEquals(15, last.at("/content/0/id").asInt());
        assertEquals(20, last.at("/content/5/id").asInt());
        assertTrue(last.get("last").asBoolean());
        assertEquals(11, get("?page=1").at("/content/0/id").asInt());
        assertTrue(get("?page=3&size=7").get("content").isEmpty());
    }

    @Test
    void createsReplacesAndDeletesUsingTheServerAssignedId() throws Exception {
        var created = send("POST", "", PRODUCT, 201);
        long id = mapper.readTree(created.body()).get("id").asLong();
        assertTrue(id > 20);
        String path = "/" + id;
        try {
            URI location = URI.create(created.headers().firstValue("Location").orElseThrow());
            assertEquals("/products" + path, location.getPath());
            assertEquals("Notebook", get(path).get("title").asString());
            String updated = PRODUCT.replace("Notebook", "Journal").replace("12.50", "9.95");
            JsonNode result = mapper.readTree(send("PUT", path, updated, 200).body());
            assertEquals(id, result.get("id").asLong());
            assertEquals("Journal", get(path).get("title").asString());
            send("PUT", path, "{}", 400);
            assertEquals(9.95, get(path).get("price").asDouble());
        } finally {
            assertEquals("", send("DELETE", path, null, 204).body());
        }
        JsonNode error = mapper.readTree(send("GET", path, null, 404).body());
        assertEquals(404, error.get("status").asInt());
        assertEquals("/products" + path, error.get("path").asString());
        assertFalse(error.get("message").asString().isBlank());
        send("PUT", path, PRODUCT, 404);
        send("DELETE", path, null, 404);
    }

    @Test
    void reportsTopLevelAndNestedValidationFailuresTogether() throws Exception {
        String invalid = """
                {"title":" ", "price":-1, "image":"invalid", "rating":{"rate":6,"count":-1}}
                """;
        JsonNode error = mapper.readTree(send("POST", "", invalid, 400).body());
        assertEquals(400, error.get("status").asInt());
        assertEquals("/products", error.get("path").asString());
        for (String field : new String[]{"title", "price", "description", "category", "image", "rating.rate", "rating.count"}) {
            assertTrue(error.get("errors").hasNonNull(field), field);
        }
        send("POST", "", PRODUCT.replace("12.50", "12.345"), 400);
        send("POST", "", PRODUCT.replace("\"count\":7", "\"count\":7.5"), 400);
        send("POST", "", "{", 400);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/0", "/-1", "/abc", "?page=-1", "?size=0", "?size=101", "?size=abc",
            "?page=2147483647&size=100"})
    void rejectsInvalidIdsAndPageParameters(String suffix) throws Exception {
        JsonNode error = mapper.readTree(send("GET", suffix, null, 400).body());
        assertEquals(400, error.get("status").asInt());
        assertFalse(error.get("message").asString().isBlank());
    }

    private JsonNode get(String suffix) throws Exception {
        return mapper.readTree(send("GET", suffix, null, 200).body());
    }

    private HttpResponse<String> send(String method, String suffix, String body, int status) throws Exception {
        URI uri = URI.create("http://127.0.0.1:" + port + "/products" + suffix);
        var request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(10));
        if (body != null) {
            request.header("Content-Type", "application/json");
        }
        request.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        var response = CLIENT.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(status, response.statusCode(), () -> method + " " + uri + " returned " + response.body());
        return response;
    }
}
