# 🛡️ Análisis de Seguridad - Coffee Shop API

## Scripts Disponibles

### 🚀 Análisis Completo
```bash
./security-scan.sh
```
Ejecuta Semgrep + Trivy juntos

### 🔍 Solo Semgrep (Código Estático)
```bash
./semgrep.sh
```
Analiza código Java, Dockerfile, Kubernetes

### 🐳 Solo Trivy (Vulnerabilidades)
```bash
./trivy.sh
```
Analiza imágenes Docker, dependencias, configuraciones

## Qué Detectan

**Semgrep:**
- Secretos hardcodeados
- Vulnerabilidades OWASP
- Problemas de código Java/Spring
- Configuraciones inseguras

**Trivy:**
- Vulnerabilidades en dependencias
- Problemas en imágenes Docker
- Configuraciones inseguras K8s
- Licencias problemáticas

## Archivos

- `security-scan.sh` - Script principal
- `semgrep.sh` - Análisis de código
- `trivy.sh` - Análisis de vulnerabilidades
- `.semgrep.yml` - Reglas Semgrep
- `.trivyignore` - Exclusiones Trivy

¡Mantén tu Coffee Shop API segura! ☕🔒
