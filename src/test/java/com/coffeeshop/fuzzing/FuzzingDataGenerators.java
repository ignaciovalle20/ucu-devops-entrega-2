package com.coffeeshop.fuzzing;

import com.coffeeshop.model.Order;
import com.coffeeshop.model.Product;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Combinators;

import java.math.BigDecimal;
import java.util.List;

/**
 * Data generators for fuzzing tests using jqwik property-based testing framework
 */
public class FuzzingDataGenerators {
    
    
    /**
     * Generates valid product names
     */
    public static Arbitrary<String> validProductNames() {
        return Arbitraries.oneOf(
            Arbitraries.strings().alpha().ofMinLength(3).ofMaxLength(50),
            Arbitraries.of(
                "Espresso", "Cappuccino", "Latte", "Americano", "Mocha", 
                "Macchiato", "Frappuccino", "Cold Brew", "Turkish Coffee",
                "Croissant", "Muffin", "Bagel", "Sandwich", "Cake"
            )
        );
    }
    
    /**
     * Generates malicious/edge case product names for security testing
     */
    public static Arbitrary<String> maliciousProductNames() {
        return Arbitraries.oneOf(
            // SQL Injection attempts
            Arbitraries.of(
                "'; DROP TABLE products; --",
                "' OR '1'='1",
                "admin'--",
                "' UNION SELECT * FROM users --"
            ),
            // XSS attempts
            Arbitraries.of(
                "<script>alert('xss')</script>",
                "javascript:alert('xss')",
                "<img src=x onerror=alert('xss')>",
                "';alert(String.fromCharCode(88,83,83))//';alert(String.fromCharCode(88,83,83))//",
                "\";alert(String.fromCharCode(88,83,83))//\";alert(String.fromCharCode(88,83,83))//"
            ),
            // Path traversal
            Arbitraries.of(
                "../../../etc/passwd",
                "..\\..\\..\\windows\\system32\\drivers\\etc\\hosts",
                "....//....//....//etc/passwd"
            ),
            // Command injection
            Arbitraries.of(
                "; cat /etc/passwd",
                "| whoami",
                "& dir",
                "`id`",
                "$(whoami)"
            ),
            // LDAP injection
            Arbitraries.of(
                "*)(uid=*",
                "*)(|(uid=*))",
                "admin)(&(password=*))"
            ),
            // NoSQL injection
            Arbitraries.of(
                "'; return db.products.find(); var dummy='",
                "{$gt: ''}",
                "{$ne: null}"
            ),
            // Buffer overflow attempts
            Arbitraries.strings().ofMinLength(1000).ofMaxLength(10000),
            // Unicode and encoding issues
            Arbitraries.of(
                "café", "naïve", "résumé", "Москва", "北京", "🚀☕️",
                "\u0000", "\u001F", "\u007F", "\uFEFF"
            ),
            // Empty and whitespace
            Arbitraries.of("", "   ", "\t", "\n", "\r\n", " \t \n "),
            // Very long strings
            Arbitraries.strings().ofLength(255),
            Arbitraries.strings().ofLength(1000)
        );
    }
    
    /**
     * Generates valid product prices
     */
    public static Arbitrary<BigDecimal> validPrices() {
        return Arbitraries.bigDecimals()
            .between(BigDecimal.valueOf(0.01), BigDecimal.valueOf(999.99))
            .ofScale(2);
    }
    
    /**
     * Generates edge case and malicious prices
     */
    public static Arbitrary<BigDecimal> edgeCasePrices() {
        return Arbitraries.oneOf(
            // Negative prices
            Arbitraries.bigDecimals().between(BigDecimal.valueOf(-999.99), BigDecimal.valueOf(-0.01)),
            // Zero price
            Arbitraries.just(BigDecimal.ZERO),
            // Very large prices
            Arbitraries.bigDecimals().between(BigDecimal.valueOf(1000000), BigDecimal.valueOf(999999999)),
            // Precision edge cases
            Arbitraries.just(new BigDecimal("0.001")), // Too many decimal places
            Arbitraries.just(new BigDecimal("999.999")), // Too many decimal places
            // Very high precision values
            Arbitraries.just(new BigDecimal("999.999")),
            Arbitraries.just(new BigDecimal("0.001"))
        );
    }
    
    /**
     * Generates valid order quantities
     */
    public static Arbitrary<Integer> validQuantities() {
        return Arbitraries.integers().between(1, 100);
    }
    
    /**
     * Generates edge case quantities
     */
    public static Arbitrary<Integer> edgeCaseQuantities() {
        return Arbitraries.oneOf(
            // Negative quantities
            Arbitraries.integers().between(-1000, -1),
            // Zero quantity
            Arbitraries.just(0),
            // Very large quantities
            Arbitraries.integers().between(1000000, Integer.MAX_VALUE),
            // Boundary values
            Arbitraries.just(Integer.MIN_VALUE),
            Arbitraries.just(Integer.MAX_VALUE)
        );
    }
    
    /**
     * Generates valid product IDs
     */
    public static Arbitrary<Long> validProductIds() {
        return Arbitraries.longs().between(1L, 1000L);
    }
    
    /**
     * Generates edge case product IDs
     */
    public static Arbitrary<Long> edgeCaseProductIds() {
        return Arbitraries.oneOf(
            // Negative IDs
            Arbitraries.longs().between(-1000L, -1L),
            // Zero ID
            Arbitraries.just(0L),
            // Very large IDs
            Arbitraries.longs().between(1000000L, Long.MAX_VALUE),
            // Boundary values
            Arbitraries.just(Long.MIN_VALUE),
            Arbitraries.just(Long.MAX_VALUE)
        );
    }
    
    /**
     * Generates valid Product objects
     */
    public static Arbitrary<Product> validProducts() {
        return Combinators.combine(
            validProductNames(),
            validPrices()
        ).as((name, price) -> {
            Product product = new Product();
            product.setName(name);
            product.setPrice(price);
            return product;
        });
    }
    
    /**
     * Generates malicious Product objects for security testing
     */
    public static Arbitrary<Product> maliciousProducts() {
        return Combinators.combine(
            Arbitraries.oneOf(maliciousProductNames(), validProductNames()),
            Arbitraries.oneOf(edgeCasePrices(), validPrices())
        ).as((name, price) -> {
            Product product = new Product();
            product.setName(name);
            product.setPrice(price);
            return product;
        });
    }
    
    /**
     * Generates valid Order objects
     */
    public static Arbitrary<Order> validOrders() {
        return Combinators.combine(
            validProductIds(),
            validQuantities()
        ).as((productId, quantity) -> {
            Order order = new Order();
            order.setProductId(productId);
            order.setQuantity(quantity);
            return order;
        });
    }
    
    /**
     * Generates malicious Order objects for security testing
     */
    public static Arbitrary<Order> maliciousOrders() {
        return Combinators.combine(
            Arbitraries.oneOf(edgeCaseProductIds(), validProductIds()),
            Arbitraries.oneOf(edgeCaseQuantities(), validQuantities())
        ).as((productId, quantity) -> {
            Order order = new Order();
            order.setProductId(productId);
            order.setQuantity(quantity);
            return order;
        });
    }
    
    /**
     * Generates random HTTP headers for testing
     */
    public static Arbitrary<String> httpHeaders() {
        return Arbitraries.oneOf(
            // Standard headers
            Arbitraries.of("application/json", "text/plain", "application/xml"),
            // Malicious content types
            Arbitraries.of(
                "application/json; charset=utf-7",
                "text/html",
                "application/javascript",
                "../../../etc/passwd",
                "<script>alert('xss')</script>"
            )
        );
    }
    
    /**
     * Generates lists of products for bulk operations testing
     */
    public static Arbitrary<List<Product>> productLists() {
        return validProducts().list().ofMinSize(0).ofMaxSize(100);
    }
    
    /**
     * Generates lists of orders for bulk operations testing
     */
    public static Arbitrary<List<Order>> orderLists() {
        return validOrders().list().ofMinSize(0).ofMaxSize(100);
    }
}
