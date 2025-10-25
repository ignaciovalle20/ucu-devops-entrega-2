#!/bin/bash

# Script para instalar Kyverno en Kubernetes
echo "🚀 Instalando Kyverno..."

# Verificar que kubectl esté disponible
if ! command -v kubectl &> /dev/null; then
    echo "❌ kubectl no está instalado o no está en el PATH"
    exit 1
fi

# Verificar conexión al cluster
if ! kubectl cluster-info &> /dev/null; then
    echo "❌ No se puede conectar al cluster de Kubernetes"
    exit 1
fi

echo "✅ Conexión al cluster verificada"

# Instalar Kyverno usando Helm (método recomendado)
if command -v helm &> /dev/null; then
    echo "📦 Instalando Kyverno con Helm..."
    helm repo add kyverno https://kyverno.github.io/kyverno/
    helm repo update
    helm install kyverno kyverno/kyverno -n kyverno --create-namespace
else
    # Instalar usando manifiestos YAML directos
    echo "📦 Instalando Kyverno con manifiestos YAML..."
    kubectl create -f https://github.com/kyverno/kyverno/releases/latest/download/install.yaml
fi

# Esperar a que Kyverno esté listo
echo "⏳ Esperando a que Kyverno esté listo..."
kubectl wait --for=condition=ready pod -l app.kubernetes.io/name=kyverno -n kyverno --timeout=300s

# Verificar instalación
echo "🔍 Verificando instalación..."
kubectl get pods -n kyverno
kubectl get crd | grep kyverno

echo "✅ Kyverno instalado correctamente!"
echo ""
echo "📋 Comandos útiles:"
echo "  - Ver pods de Kyverno: kubectl get pods -n kyverno"
echo "  - Ver políticas: kubectl get cpol"
echo "  - Ver eventos de políticas: kubectl get events --field-selector reason=PolicyViolation"
