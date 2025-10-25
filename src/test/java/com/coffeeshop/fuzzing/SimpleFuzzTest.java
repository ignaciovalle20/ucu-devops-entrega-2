package com.coffeeshop.fuzzing;

import net.jqwik.api.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

/**
 * Pruebas de fuzzing simplificadas para validar los generadores de datos
 */
public class SimpleFuzzTest {
    
    /**
     * Test simple de generación de strings maliciosos
     */
    @Property(tries = 50)
    void testMaliciousStringGeneration(@ForAll("maliciousStrings") String input) {
        // Validar que los strings maliciosos se generen correctamente
        System.out.println("Generated malicious string: " + FuzzingUtils.sanitizeForLogging(input));
        
        // Verificar que no cause excepciones inesperadas
        boolean isMalicious = FuzzingUtils.isPotentiallyMalicious(input);
        
        // Log para análisis
        if (isMalicious) {
            System.out.println("✓ Detected as potentially malicious: " + FuzzingUtils.sanitizeForLogging(input));
        }
    }
    
    /**
     * Test simple de generación de precios
     */
    @Property(tries = 50)
    void testPriceGeneration(@ForAll("prices") BigDecimal price) {
        System.out.println("Generated price: " + price);
        
        // Validar que el precio no cause excepciones
        String priceStr = price.toString();
        
        // Verificar casos límite
        if (price.compareTo(BigDecimal.ZERO) < 0) {
            System.out.println("✓ Generated negative price: " + price);
        }
        if (price.compareTo(BigDecimal.valueOf(1000)) > 0) {
            System.out.println("✓ Generated large price: " + price);
        }
    }
    
    /**
     * Test simple de validación de seguridad
     */
    @Property(tries = 30)
    void testSecurityValidation(@ForAll("maliciousStrings") String input) {
        // Simular una respuesta que podría contener información sensible
        String mockResponse = "Error processing: " + input;
        
        // Verificar que la validación de seguridad funcione
        boolean hasSecurity = FuzzingUtils.containsSecurityIssue(mockResponse);
        
        if (hasSecurity) {
            System.out.println("⚠️ Security issue detected in response with input: " + 
                FuzzingUtils.sanitizeForLogging(input));
        }
    }
    
    /**
     * Test básico de JSON malformado
     */
    @Test
    void testMalformedJsonHandling() {
        String[] malformedJsons = {
            "{\"name\": }",
            "{\"name\": \"test\",}",
            "{\"name\": \"test\" \"price\": 10}",
            "null",
            "[]",
            "",
            "{"
        };
        
        for (String json : malformedJsons) {
            System.out.println("Testing malformed JSON: " + FuzzingUtils.sanitizeForLogging(json));
            
            // Simular procesamiento de JSON malformado
            try {
                // En una aplicación real, esto causaría una excepción
                if (json.isEmpty() || json.equals("{")) {
                    System.out.println("✓ Would reject malformed JSON: " + FuzzingUtils.sanitizeForLogging(json));
                }
            } catch (Exception e) {
                System.out.println("✓ Exception handled for: " + FuzzingUtils.sanitizeForLogging(json));
            }
        }
    }
    
    // Generadores de datos
    
    @Provide
    Arbitrary<String> maliciousStrings() {
        return Arbitraries.oneOf(
            // SQL Injection
            Arbitraries.of("'; DROP TABLE products; --", "' OR '1'='1", "admin'--"),
            // XSS
            Arbitraries.of("<script>alert('xss')</script>", "javascript:alert('xss')"),
            // Path Traversal
            Arbitraries.of("../../../etc/passwd", "..\\..\\..\\windows\\system32"),
            // Command Injection
            Arbitraries.of("; cat /etc/passwd", "| whoami", "& dir"),
            // Buffer overflow
            Arbitraries.strings().ofLength(1000),
            // Normal strings for comparison
            Arbitraries.strings().alpha().ofMinLength(1).ofMaxLength(50)
        );
    }
    
    @Provide
    Arbitrary<BigDecimal> prices() {
        return Arbitraries.oneOf(
            // Valid prices
            Arbitraries.bigDecimals().between(BigDecimal.valueOf(0.01), BigDecimal.valueOf(999.99)),
            // Edge cases
            Arbitraries.just(BigDecimal.ZERO),
            Arbitraries.bigDecimals().between(BigDecimal.valueOf(-100), BigDecimal.valueOf(-0.01)),
            Arbitraries.bigDecimals().between(BigDecimal.valueOf(1000), BigDecimal.valueOf(999999))
        );
    }
}
