package com.kowshik.store;

import java.io.IOException;
import java.time.Duration;
import java.util.Arrays;

import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

@Component
public class CatalogInitializer implements ApplicationRunner {
    enum Source { SNAPSHOT, LIVE }

    private final ProductRepository products;
    private final EntityManager entityManager;
    private final ObjectMapper mapper;
    private final Source source;

    public CatalogInitializer(ProductRepository products, EntityManager entityManager,
                              ObjectMapper mapper, @Value("${store.catalog-source}") Source source) {
        this.products = products;
        this.entityManager = entityManager;
        this.mapper = mapper;
        this.source = source;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        // An empty catalog can be intentional. Keep the marker in the same transaction as the products.
        if (entityManager.find(CatalogImport.class, CatalogImport.FAKE_STORE) != null) {
            return;
        }

        ProductDetails[] catalog = source == Source.LIVE ? fetchProducts() : readSnapshot();
        if (catalog == null || catalog.length == 0) {
            throw new IllegalStateException("The Fake Store catalog was empty");
        }
        products.saveAll(Arrays.stream(catalog).map(Product::new).toList());
        entityManager.persist(new CatalogImport(source.name()));
    }

    private ProductDetails[] readSnapshot() throws IOException {
        try (var data = new ClassPathResource("products.json").getInputStream()) {
            return mapper.readValue(data, ProductDetails[].class);
        }
    }

    private ProductDetails[] fetchProducts() {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(10));
        return RestClient.builder().requestFactory(factory).build()
                .get().uri("https://fakestoreapi.com/products")
                .retrieve().body(ProductDetails[].class);
    }
}
