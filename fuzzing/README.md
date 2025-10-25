# FFUF Fuzzing para Coffee Shop API

Este directorio contiene herramientas de fuzzing usando **ffuf** (Fuzz Faster U Fool) para probar la seguridad de la Coffee Shop API.

## 🚀 Inicio Rápido

### 1. Instalar ffuf
```bash
brew install ffuf
```

### 2. Ejecutar la API
Asegúrate de que tu Coffee Shop API esté ejecutándose:
```bash
# En el directorio raíz del proyecto
mvn spring-boot:run
# O usando Docker
docker-compose up
```

### 3. Ejecutar prueba rápida
```bash
./fuzzing/quick-ffuf.sh
# O especificar URL diferente
./fuzzing/quick-ffuf.sh http://localhost:8080
```

### 4. Ejecutar suite completa
```bash
./fuzzing/ffuf-coffee-shop.sh
```

## 📁 Estructura de Archivos

```
fuzzing/
├── README.md                 # Este archivo
├── ffuf-coffee-shop.sh      # Script principal de fuzzing
├── quick-ffuf.sh            # Script de prueba rápida
├── wordlists/               # Listas de palabras para fuzzing
│   ├── endpoints.txt        # Endpoints y directorios comunes
│   ├── ids.txt             # IDs y valores para probar
│   ├── parameters.txt      # Parámetros HTTP comunes
│   └── payloads.txt        # Payloads de seguridad (SQLi, XSS, etc.)
└── reports/                # Reportes generados (se crea automáticamente)
```

## 🎯 Tipos de Fuzzing Incluidos

### 1. **Descubrimiento de Endpoints**
- Busca directorios y endpoints ocultos
- Prueba rutas comunes de APIs
- Identifica endpoints no documentados

### 2. **Fuzzing de IDs**
- Prueba diferentes tipos de IDs en endpoints
- Detecta vulnerabilidades de enumeración
- Identifica rangos de IDs válidos

### 3. **Fuzzing de Parámetros**
- Prueba parámetros GET desconocidos
- Identifica parámetros ocultos
- Detecta filtros y opciones no documentadas

### 4. **Fuzzing de Headers**
- Prueba headers HTTP personalizados
- Identifica headers que afectan el comportamiento
- Detecta vulnerabilidades de bypass

### 5. **Fuzzing de POST Data**
- Prueba diferentes payloads JSON
- Identifica campos ocultos o sensibles
- Detecta vulnerabilidades de validación

### 6. **Pruebas de SQL Injection**
- Inyecta payloads de SQLi comunes
- Detecta errores de base de datos
- Identifica posibles vulnerabilidades

## 🔧 Uso Avanzado

### Ejecutar tests específicos
```bash
# Solo descubrimiento de directorios
./fuzzing/ffuf-coffee-shop.sh directories

# Solo fuzzing de IDs
./fuzzing/ffuf-coffee-shop.sh ids

# Solo pruebas de SQL injection
./fuzzing/ffuf-coffee-shop.sh sqli

# Ver todas las opciones
./fuzzing/ffuf-coffee-shop.sh help
```

### Configurar variables de entorno
```bash
# Cambiar URL base
export API_BASE_URL="http://localhost:9090"

# Ajustar número de threads
export THREADS=20

# Cambiar delay entre requests
export DELAY="50ms"

# Cambiar timeout
export TIMEOUT="15"

./fuzzing/ffuf-coffee-shop.sh
```

### Comandos ffuf manuales

#### Descubrimiento básico de endpoints:
```bash
ffuf -w fuzzing/wordlists/endpoints.txt \
     -u http://localhost:8080/FUZZ \
     -mc 200,201,202,204,301,302,307,401,403,405
```

#### Fuzzing de IDs de productos:
```bash
ffuf -w fuzzing/wordlists/ids.txt \
     -u http://localhost:8080/api/products/FUZZ \
     -mc 200,400,404,500
```

#### Fuzzing de parámetros GET:
```bash
ffuf -w fuzzing/wordlists/parameters.txt \
     -u "http://localhost:8080/api/products?FUZZ=test" \
     -mc 200,400,500
```

#### Fuzzing de headers:
```bash
ffuf -w fuzzing/wordlists/parameters.txt \
     -u http://localhost:8080/api/products \
     -H "FUZZ: test" \
     -mc 200,400,500
```

#### Fuzzing de POST data:
```bash
ffuf -w fuzzing/wordlists/payloads.txt \
     -u http://localhost:8080/api/products \
     -X POST \
     -H "Content-Type: application/json" \
     -d '{"name":"FUZZ","price":10.99}' \
     -mc 200,201,400,422,500
```

## 📊 Interpretación de Resultados

### Códigos de respuesta importantes:
- **200-299**: Respuestas exitosas (revisar si son esperadas)
- **400**: Bad Request (posible validación de entrada)
- **401**: No autorizado (endpoint protegido)
- **403**: Prohibido (posible bypass de autorización)
- **404**: No encontrado (normal para muchos tests)
- **500**: Error del servidor (⚠️ **IMPORTANTE** - posible vulnerabilidad)

### Qué buscar:
1. **Endpoints inesperados** que respondan 200
2. **Errores 500** que revelen información sensible
3. **Diferencias en tiempo de respuesta** que indiquen procesamiento
4. **Mensajes de error** que revelen estructura interna
5. **Headers de respuesta** inusuales

## 🛡️ Consideraciones de Seguridad

### ⚠️ **IMPORTANTE**: 
- Solo ejecuta estos tests en **TUS PROPIAS APLICACIONES**
- No uses estos scripts contra sistemas de terceros sin permiso explícito
- Algunos payloads pueden ser detectados por WAFs o sistemas de monitoreo

### Buenas prácticas:
1. **Ejecuta en entorno de desarrollo/testing**
2. **Ajusta delays** para no sobrecargar el servidor
3. **Revisa logs** del servidor durante las pruebas
4. **Documenta vulnerabilidades** encontradas
5. **Implementa fixes** antes de pasar a producción

## 🔄 Comparación con jqwik

| Aspecto | ffuf | jqwik (tu script actual) |
|---------|------|--------------------------|
| **Velocidad** | ⚡ Muy rápido | 🐌 Más lento |
| **Facilidad de uso** | 🎯 Simple, línea de comandos | 🔧 Requiere código Java |
| **Tipos de fuzzing** | 🌐 Web/HTTP específico | 🔀 Property-based general |
| **Reportes** | 📊 JSON, fácil de parsear | 📝 Reportes de Maven/JUnit |
| **Configuración** | ⚙️ Flags de línea de comandos | 🏗️ Código y anotaciones |
| **Detección de vulnerabilidades** | 🛡️ Enfocado en seguridad web | 🧪 Enfocado en lógica de negocio |

## 🚀 Próximos Pasos

1. **Ejecuta las pruebas** y revisa los reportes
2. **Investiga manualmente** cualquier resultado sospechoso
3. **Implementa fixes** para vulnerabilidades encontradas
4. **Integra ffuf** en tu pipeline de CI/CD
5. **Personaliza wordlists** según tu aplicación específica

## 📚 Recursos Adicionales

- [Documentación oficial de ffuf](https://github.com/ffuf/ffuf)
- [OWASP Testing Guide](https://owasp.org/www-project-web-security-testing-guide/)
- [SecLists - Wordlists para fuzzing](https://github.com/danielmiessler/SecLists)
