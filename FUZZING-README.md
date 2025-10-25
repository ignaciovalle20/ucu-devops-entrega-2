# Fuzzing Tests Implementation

Este documento describe la implementación de pruebas de fuzzing para la API Coffee Shop, diseñadas para detectar vulnerabilidades de seguridad y problemas de robustez.

## 🎯 Objetivos del Fuzzing

Las pruebas de fuzzing implementadas tienen como objetivo:

1. **Detección de Vulnerabilidades de Seguridad**
   - Inyección SQL
   - Cross-Site Scripting (XSS)
   - Traversal de directorios
   - Inyección de comandos
   - Inyección LDAP y NoSQL

2. **Validación de Robustez**
   - Manejo de datos malformados
   - Casos límite en parámetros
   - Desbordamiento de buffer
   - Condiciones de carrera

3. **Prevención de Filtración de Información**
   - Stack traces en respuestas
   - Información de base de datos
   - Rutas del sistema
   - Detalles de configuración

## 🏗️ Arquitectura de las Pruebas

### Componentes Principales

1. **FuzzingDataGenerators.java**
   - Generadores de datos válidos y maliciosos
   - Patrones de ataque comunes
   - Casos límite y edge cases

2. **FuzzingUtils.java**
   - Utilidades para validación de seguridad
   - Detección de patrones peligrosos
   - Validación de tiempos de respuesta

3. **ProductApiFuzzTest.java**
   - Pruebas de fuzzing para endpoints de productos
   - Validación de CRUD operations
   - Pruebas de headers maliciosos

4. **OrderApiFuzzTest.java**
   - Pruebas de fuzzing para endpoints de órdenes
   - Validación de JSON malformado
   - Pruebas de concurrencia

## 🔧 Tecnologías Utilizadas

- **jqwik**: Framework de property-based testing para Java
- **JavaFaker**: Generación de datos de prueba realistas
- **Spring Boot Test**: Integración con el contexto de Spring
- **MockMvc**: Simulación de requests HTTP

## 🚀 Ejecución de las Pruebas

### Opción 1: Script Automatizado (Recomendado)

```bash
# Ejecutar todas las pruebas de fuzzing
./scripts/run-fuzzing-tests.sh

# Ejecutar solo pruebas rápidas
./scripts/run-fuzzing-tests.sh quick

# Ejecutar pruebas enfocadas en seguridad
./scripts/run-fuzzing-tests.sh security

# Ejecutar pruebas intensivas de estrés
./scripts/run-fuzzing-tests.sh stress
```

### Opción 2: Maven Directo

```bash
# Ejecutar con perfil de fuzzing
mvn test -Pfuzzing

# Ejecutar solo tests de fuzzing
mvn test -Pfuzzing -Dtest="*FuzzTest"

# Configurar número de intentos
mvn test -Pfuzzing -Djqwik.tries.default=1000
```

## 📊 Tipos de Pruebas Implementadas

### 1. Pruebas de Validación de Entrada

```java
@Property(tries = 500)
void fuzzCreateProductWithValidData(@ForAll("validProducts") Product product)
```

- Valida que datos válidos sean procesados correctamente
- Verifica que no se produzcan errores del servidor
- Confirma que las respuestas no contengan información sensible

### 2. Pruebas de Seguridad con Datos Maliciosos

```java
@Property(tries = 1000)
void fuzzCreateProductWithMaliciousData(@ForAll("maliciousProducts") Product product)
```

- Inyecta payloads maliciosos comunes
- Verifica que los ataques sean rechazados apropiadamente
- Confirma que no se filtre información sensible

### 3. Pruebas de Casos Límite

```java
@Property(tries = 300)
void fuzzGetProductById(@ForAll("productIds") Long productId)
```

- Prueba con IDs inválidos, negativos, muy grandes
- Verifica manejo de parámetros nulos
- Confirma respuestas apropiadas para casos límite

### 4. Pruebas de Concurrencia

```java
@Property(tries = 100)
void fuzzConcurrentOrderCreation(@ForAll("validOrders") Order order1, @ForAll("validOrders") Order order2)
```

- Simula requests concurrentes
- Detecta condiciones de carrera
- Verifica integridad de datos bajo carga

## 🛡️ Patrones de Seguridad Detectados

### Inyección SQL
```java
"'; DROP TABLE products; --"
"' OR '1'='1"
"admin'--"
```

### Cross-Site Scripting (XSS)
```java
"<script>alert('xss')</script>"
"javascript:alert('xss')"
"<img src=x onerror=alert('xss')>"
```

### Path Traversal
```java
"../../../etc/passwd"
"..\\..\\..\\windows\\system32\\drivers\\etc\\hosts"
```

### Command Injection
```java
"; cat /etc/passwd"
"| whoami"
"& dir"
"`id`"
```

## 📈 Métricas y Reportes

### Configuración de Intentos por Defecto

- **Pruebas rápidas**: 100 intentos por propiedad
- **Pruebas estándar**: 500 intentos por propiedad
- **Pruebas intensivas**: 1000+ intentos por propiedad

### Reportes Generados

Los reportes se generan en `target/fuzzing-reports/` e incluyen:

- **XML Reports**: Resultados detallados de cada test
- **Summary Report**: Resumen ejecutivo con estadísticas
- **Security Findings**: Vulnerabilidades detectadas
- **Performance Metrics**: Tiempos de respuesta y throughput

## 🔍 Validaciones de Seguridad

### Detección de Filtración de Información

```java
private static final List<Pattern> SECURITY_PATTERNS = Arrays.asList(
    Pattern.compile("(?i)sql.*error"),
    Pattern.compile("(?i)exception.*at.*\\(.*\\.java:\\d+\\)"),
    Pattern.compile("(?i)/[a-z]+/[^\\s]*"), // Unix paths
    Pattern.compile("(?i)springframework")
);
```

### Validación de Tiempos de Respuesta

```java
public static void validateResponseTime(long startTime, long endTime, String testContext) {
    long responseTime = endTime - startTime;
    long maxResponseTime = 30000; // 30 segundos max
    
    if (responseTime > maxResponseTime) {
        throw new AssertionError("Response time too slow: " + responseTime + "ms");
    }
}
```

## 🎛️ Configuración Avanzada

### Personalización de Generadores

```java
@Provide
Arbitrary<Product> customProducts() {
    return Combinators.combine(
        Arbitraries.strings().alpha().ofMinLength(1).ofMaxLength(100),
        Arbitraries.bigDecimals().between(BigDecimal.ZERO, BigDecimal.valueOf(1000))
    ).as(Product::new);
}
```

### Configuración de jqwik

```xml
<systemPropertyVariables>
    <jqwik.tries.default>1000</jqwik.tries.default>
    <jqwik.maxdiscardratio.default>10</jqwik.maxdiscardratio.default>
    <jqwik.reporting.onlyfailures>false</jqwik.reporting.onlyfailures>
</systemPropertyVariables>
```

## 🚨 Interpretación de Resultados

### Resultados Exitosos ✅
- Todos los tests pasan
- No se detectan vulnerabilidades
- Tiempos de respuesta dentro de límites
- No hay filtración de información

### Warnings ⚠️
- Inputs maliciosos aceptados inesperadamente
- Tiempos de respuesta lentos pero aceptables
- Respuestas verbosas pero sin información sensible

### Fallos Críticos ❌
- Filtración de stack traces
- Información de base de datos expuesta
- Inyecciones exitosas
- Tiempos de respuesta excesivos

## 🔧 Troubleshooting

### Problemas Comunes

1. **OutOfMemoryError**
   ```bash
   export MAVEN_OPTS="-Xmx4g -XX:MaxPermSize=512m"
   ```

2. **Tests muy lentos**
   ```bash
   mvn test -Pfuzzing -Djqwik.tries.default=100
   ```

3. **Falsos positivos**
   - Revisar patrones de detección en `FuzzingUtils.java`
   - Ajustar umbrales de tiempo de respuesta

### Logs de Debug

```bash
mvn test -Pfuzzing -Djqwik.reporting.onlyfailures=false -X
```

## 📚 Referencias

- [jqwik Documentation](https://jqwik.net/)
- [OWASP Testing Guide](https://owasp.org/www-project-web-security-testing-guide/)
- [Property-Based Testing](https://hypothesis.works/articles/what-is-property-based-testing/)

## 🤝 Contribución

Para agregar nuevas pruebas de fuzzing:

1. Crear nuevos generadores en `FuzzingDataGenerators.java`
2. Implementar validaciones en `FuzzingUtils.java`
3. Agregar tests en las clases `*FuzzTest.java`
4. Actualizar el script de ejecución
5. Documentar nuevos patrones de ataque

## 📝 Notas de Implementación

- Las pruebas están diseñadas para ser no destructivas
- Se utilizan transacciones para aislar los tests
- Los datos maliciosos están sanitizados en los logs
- Se incluyen timeouts para prevenir tests infinitos
- Los reportes son generados automáticamente
