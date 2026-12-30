package com.kowshik.store;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/products")
public class ProductController {
    private static final int MAX_PAGE_SIZE = 100;
    // JPA uses an int for the first row offset. Keep every allowed page and size combination in range.
    private static final int MAX_PAGE_NUMBER = Integer.MAX_VALUE / MAX_PAGE_SIZE;

    private final ProductService products;

    public ProductController(ProductService products) {
        this.products = products;
    }

    @GetMapping(params = {"!page", "!size"})
    public List<Product> getAll() {
        return products.findAll();
    }

    @GetMapping
    public ProductPage getPage(
            @RequestParam(defaultValue = "0") @PositiveOrZero @Max(MAX_PAGE_NUMBER) int page,
            @RequestParam(defaultValue = "10") @Positive @Max(MAX_PAGE_SIZE) int size) {
        return new ProductPage(products.findPage(page, size));
    }

    @GetMapping("/{id}")
    public Product getById(@PathVariable @Positive long id) {
        return products.findById(id);
    }

    @PostMapping
    public ResponseEntity<Product> create(@Valid @RequestBody ProductDetails details) {
        Product created = products.create(details);
        return ResponseEntity.created(URI.create("/products/" + created.getId())).body(created);
    }

    @PutMapping("/{id}")
    public Product update(@PathVariable @Positive long id, @Valid @RequestBody ProductDetails details) {
        return products.update(id, details);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable @Positive long id) {
        products.delete(id);
    }

    public record ProductPage(List<Product> content, int number, int size, long totalElements,
                              int totalPages, boolean first, boolean last) {
        ProductPage(Page<Product> page) {
            this(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(),
                    page.getTotalPages(), page.isFirst(), page.isLast());
        }
    }
}
