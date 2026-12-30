package com.kowshik.store;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.Valid;

@Entity
@Table(name = "products")
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Embedded
    @Valid
    private ProductDetails details;

    protected Product() {
    }

    Product(ProductDetails details) {
        this.details = details;
    }

    public Long getId() {
        return id;
    }

    @JsonUnwrapped
    public ProductDetails getDetails() {
        return details;
    }

    void replaceWith(ProductDetails details) {
        this.details = details;
    }
}
