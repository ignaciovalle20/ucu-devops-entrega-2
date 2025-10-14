package com.coffeeshop.service;

import com.coffeeshop.model.Product;
import com.coffeeshop.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ProductService {
    
    @Autowired
    private ProductRepository productRepository;
    
    public Product createProduct(Product product) {
        if (product.getName() == null || product.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Product name cannot be null or empty");
        }
        if (product.getPrice() == null || product.getPrice().compareTo(java.math.BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Product price must be greater than zero");
        }
        if (productRepository.existsByName(product.getName())) {
            throw new IllegalArgumentException("Product with this name already exists");
        }
        return productRepository.save(product);
    }
    
    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }
    
    public Optional<Product> getProductById(Long id) {
        return productRepository.findById(id);
    }
    
    public Optional<Product> updateProduct(Long id, Product product) {
        return productRepository.findById(id)
                .map(existingProduct -> {
                    if (product.getName() != null && !product.getName().trim().isEmpty()) {
                        // Check if name is being changed and if new name already exists
                        if (!existingProduct.getName().equals(product.getName()) && 
                            productRepository.existsByName(product.getName())) {
                            throw new IllegalArgumentException("Product with this name already exists");
                        }
                        existingProduct.setName(product.getName());
                    }
                    if (product.getPrice() != null && product.getPrice().compareTo(java.math.BigDecimal.ZERO) > 0) {
                        existingProduct.setPrice(product.getPrice());
                    }
                    return productRepository.save(existingProduct);
                });
    }
    
    public boolean deleteProduct(Long id) {
        if (productRepository.existsById(id)) {
            productRepository.deleteById(id);
            return true;
        }
        return false;
    }
}
