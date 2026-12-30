package com.kowshik.store;

import java.io.IOException;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.NONE;

@SpringBootTest(webEnvironment = NONE, properties = {
        "spring.datasource.url=jdbc:h2:mem:importtest", "store.catalog-source=SNAPSHOT"
})
class CatalogInitializerTest {

    @Autowired CatalogInitializer initializer;
    @Autowired ProductRepository products;

    @Test
    @Transactional
    void subsequentImportsRespectDeletionsEvenWhenTheCatalogIsEmpty() throws IOException {
        assertEquals(20, products.count());
        products.deleteById(1L);
        initializer.run(null);
        assertEquals(19, products.count());

        products.deleteAllInBatch();
        initializer.run(null);
        assertEquals(0, products.count());
    }
}
