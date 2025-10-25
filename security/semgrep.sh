#!/bin/bash

# Script simple para análisis de seguridad con Semgrep
# Uso: ./semgrep.sh

echo "☕ Analizando Coffee Shop API con Semgrep..."

# Crear directorio temporal para evitar problemas de permisos
TEMP_DIR=$(mktemp -d)
cp -r ../src/ ../pom.xml ../Dockerfile ../k8s/ .semgrep.yml "$TEMP_DIR/" 2>/dev/null

# Ejecutar análisis
docker run --rm -v "$TEMP_DIR:/src" returntocorp/semgrep \
    semgrep --config=auto --text /src

# Limpiar
rm -rf "$TEMP_DIR"

echo "✅ Análisis completado"
