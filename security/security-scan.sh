#!/bin/bash

# Script maestro para análisis completo de seguridad
# Ejecuta Semgrep y Trivy juntos

echo "🛡️ ANÁLISIS COMPLETO DE SEGURIDAD - Coffee Shop API"
echo "=================================================="

# Ejecutar Semgrep (análisis de código estático)
echo "1️⃣ Ejecutando Semgrep..."
./semgrep.sh

echo ""
echo "2️⃣ Ejecutando Trivy..."
./trivy.sh

echo ""
echo "🎉 Análisis de seguridad completado!"
echo "📊 Revisa los resultados arriba para problemas encontrados"
