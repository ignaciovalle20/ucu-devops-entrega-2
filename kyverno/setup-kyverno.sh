#!/bin/bash

# Script principal para configurar Kyverno y las políticas
echo "🎯 Configuración completa de Kyverno con políticas de seguridad"
echo "=============================================================="

# Colores para output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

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

# Función para preguntar al usuario
ask_user() {
    local question=$1
    local default=$2
    echo -n "$question [$default]: "
    read answer
    echo ${answer:-$default}
}

echo ""
print_status "INFO" "Este script instalará Kyverno y aplicará políticas de seguridad"
print_status "WARNING" "Asegúrate de tener kubectl configurado y acceso al cluster"

echo ""
response=$(ask_user "¿Continuar con la instalación?" "y")

if [[ $response != "y" && $response != "Y" && $response != "yes" ]]; then
    print_status "INFO" "Instalación cancelada"
    exit 0
fi

# Paso 1: Instalar Kyverno
echo ""
print_status "INFO" "Paso 1: Instalando Kyverno..."
if ./install-kyverno.sh; then
    print_status "SUCCESS" "Kyverno instalado correctamente"
else
    print_status "FAIL" "Error al instalar Kyverno"
    exit 1
fi

# Paso 2: Aplicar políticas
echo ""
print_status "INFO" "Paso 2: Aplicando políticas de seguridad..."
if kubectl apply -f disallow-latest-tag.yaml; then
    print_status "SUCCESS" "Políticas aplicadas correctamente"
else
    print_status "FAIL" "Error al aplicar políticas"
    exit 1
fi

# Paso 3: Esperar a que las políticas estén listas
echo ""
print_status "INFO" "Paso 3: Esperando a que las políticas estén activas..."
sleep 10

# Paso 4: Ejecutar pruebas
echo ""
print_status "INFO" "Paso 4: Ejecutando pruebas de validación..."
if ./test-policies.sh; then
    print_status "SUCCESS" "Pruebas completadas"
else
    print_status "WARNING" "Algunas pruebas fallaron - revisar output anterior"
fi

# Resumen final
echo ""
echo "🎉 ¡Configuración completada!"
echo "=============================="
print_status "SUCCESS" "Kyverno está instalado y funcionando"
print_status "SUCCESS" "Políticas de seguridad están activas"
print_status "INFO" "Las imágenes con etiqueta 'latest' ahora serán rechazadas"

echo ""
echo "📋 Próximos pasos:"
echo "  1. Revisar el README.md para más detalles"
echo "  2. Probar deployments con: kubectl apply -f examples/"
echo "  3. Monitorear violaciones con: kubectl get events --field-selector reason=PolicyViolation"

echo ""
print_status "INFO" "Para más información, consulta el README.md"
