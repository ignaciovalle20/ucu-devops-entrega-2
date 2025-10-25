#!/bin/bash

# Script simple para análisis de vulnerabilidades con Trivy
# Uso: ./trivy.sh

echo "🔍 Analizando Coffee Shop API con Trivy..."

# Análisis de imagen Docker
if [ -f "../Dockerfile" ]; then
    echo "🐳 Analizando imagen Docker..."
    docker run --rm -v /var/run/docker.sock:/var/run/docker.sock \
        -v "$(pwd)/..:/workspace" \
        aquasec/trivy image --format table \
        $(docker build -q -f ../Dockerfile ..)
fi

# Análisis del filesystem
echo "📁 Analizando código fuente..."
docker run --rm -v "$(pwd)/..:/workspace" \
    aquasec/trivy fs --format table /workspace

# Análisis de configuraciones
echo "⚙️ Analizando configuraciones..."
docker run --rm -v "$(pwd)/..:/workspace" \
    aquasec/trivy config /workspace

echo "✅ Análisis Trivy completado"
