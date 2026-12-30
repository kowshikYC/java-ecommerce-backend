package com.kowshik.store;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProductService {
    private static final Sort ID_ORDER = Sort.by("id");
    private final ProductRepository products;

    public ProductService(ProductRepository products) {
        this.products = products;
    }

    public List<Product> findAll() {
        return products.findAll(ID_ORDER);
    }

    public Page<Product> findPage(int page, int size) {
        return products.findAll(PageRequest.of(page, size, ID_ORDER));
    }

    public Product findById(long id) {
        return products.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
    }

    @Transactional
    public Product create(ProductDetails details) {
        return products.save(new Product(details));
    }

    @Transactional
    public Product update(long id, ProductDetails details) {
        Product product = findById(id);
        product.replaceWith(details);
        return product;
    }

    @Transactional
    public void delete(long id) {
        products.delete(findById(id));
    }
}
