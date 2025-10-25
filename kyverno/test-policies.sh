#!/bin/bash

# Script para probar las políticas de Kyverno
echo "🧪 Probando políticas de Kyverno..."

# Colores para output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Función para imprimir con colores
print_status() {
    local status=$1
    local message=$2
    case $status in
        "SUCCESS")
            echo -e "${GREEN}✅ $message${NC}"
            ;;
        "FAIL")
            echo -e "${RED}❌ $message${NC}"
            ;;
        "INFO")
            echo -e "${BLUE}ℹ️  $message${NC}"
            ;;
        "WARNING")
            echo -e "${YELLOW}⚠️  $message${NC}"
            ;;
    esac
}

# Verificar que kubectl esté disponible
if ! command -v kubectl &> /dev/null; then
    print_status "FAIL" "kubectl no está instalado o no está en el PATH"
    exit 1
fi

# Verificar conexión al cluster
if ! kubectl cluster-info &> /dev/null; then
    print_status "FAIL" "No se puede conectar al cluster de Kubernetes"
    exit 1
fi

print_status "SUCCESS" "Conexión al cluster verificada"

# Verificar que Kyverno esté instalado
if ! kubectl get pods -n kyverno &> /dev/null; then
    print_status "FAIL" "Kyverno no está instalado. Ejecuta ./install-kyverno.sh primero"
    exit 1
fi

print_status "SUCCESS" "Kyverno está instalado"

# Aplicar las políticas
echo ""
print_status "INFO" "Aplicando políticas de Kyverno..."
kubectl apply -f disallow-latest-tag.yaml

# Esperar un poco para que las políticas se apliquen
sleep 5

# Verificar que las políticas estén activas
echo ""
print_status "INFO" "Verificando políticas aplicadas..."
kubectl get cpol

echo ""
print_status "INFO" "Iniciando pruebas..."

# Test 1: Deployment con latest (debería fallar)
echo ""
echo "=== Test 1: Deployment con etiqueta 'latest' (debería FALLAR) ==="
if kubectl apply -f examples/bad-deployment-latest.yaml --dry-run=server 2>/dev/null; then
    print_status "FAIL" "❌ La política NO funcionó - deployment con 'latest' fue aceptado"
else
    print_status "SUCCESS" "✅ La política funcionó - deployment con 'latest' fue rechazado"
fi

# Test 2: Deployment sin etiqueta (debería fallar)
echo ""
echo "=== Test 2: Deployment sin etiqueta (debería FALLAR) ==="
if kubectl apply -f examples/bad-deployment-no-tag.yaml --dry-run=server 2>/dev/null; then
    print_status "FAIL" "❌ La política NO funcionó - deployment sin etiqueta fue aceptado"
else
    print_status "SUCCESS" "✅ La política funcionó - deployment sin etiqueta fue rechazado"
fi

# Test 3: Deployment con etiquetas específicas (debería pasar)
echo ""
echo "=== Test 3: Deployment con etiquetas específicas (debería PASAR) ==="
if kubectl apply -f examples/good-deployment.yaml --dry-run=server 2>/dev/null; then
    print_status "SUCCESS" "✅ La política funcionó - deployment con etiquetas específicas fue aceptado"
else
    print_status "FAIL" "❌ La política es muy restrictiva - deployment válido fue rechazado"
fi

echo ""
print_status "INFO" "Pruebas completadas!"

# Mostrar información adicional
echo ""
echo "📋 Comandos útiles para monitorear:"
echo "  - Ver políticas: kubectl get cpol"
echo "  - Ver violaciones: kubectl get events --field-selector reason=PolicyViolation"
echo "  - Ver detalles de política: kubectl describe cpol disallow-latest-tag"
echo "  - Ver logs de Kyverno: kubectl logs -n kyverno -l app.kubernetes.io/name=kyverno"

echo ""
print_status "INFO" "Para aplicar realmente los deployments (sin --dry-run), usa:"
echo "  kubectl apply -f examples/good-deployment.yaml"
