package com.kowshik.store;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
class CatalogImport {
    static final String FAKE_STORE = "fake-store";

    @Id
    private String catalog;
    private String source;
    private Instant importedAt;

    protected CatalogImport() {
    }

    CatalogImport(String source) {
        this.catalog = FAKE_STORE;
        this.source = source;
        this.importedAt = Instant.now();
    }
}
