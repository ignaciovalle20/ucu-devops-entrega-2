#!/bin/bash

# Script para instalar Falco en Kubernetes
# Falco es una herramienta de seguridad en tiempo real para Kubernetes

set -e

# Colores para output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Función para logging
log() {
    echo -e "${GREEN}[INFO]${NC} $1"
}

warn() {
    echo -e "${YELLOW}[WARN]${NC} $1"
}

error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

# Verificar que kubectl está disponible
if ! command -v kubectl &> /dev/null; then
    error "kubectl no está instalado o no está en el PATH"
    exit 1
fi

# Verificar que helm está disponible
export PATH="$HOME/bin:$PATH"
if ! command -v helm &> /dev/null; then
    error "helm no está instalado o no está en el PATH"
    log "Instalando Helm en directorio personal..."
    mkdir -p ~/bin
    curl -fsSL -o get_helm.sh https://raw.githubusercontent.com/helm/helm/main/scripts/get-helm-3
    chmod +x get_helm.sh
    HELM_INSTALL_DIR=~/bin ./get_helm.sh --no-sudo
    rm get_helm.sh
    export PATH="$HOME/bin:$PATH"
    
    if ! command -v helm &> /dev/null; then
        error "No se pudo instalar Helm correctamente"
        exit 1
    fi
fi

# Verificar conexión al cluster
log "Verificando conexión al cluster de Kubernetes..."
if ! kubectl cluster-info &> /dev/null; then
    error "No se puede conectar al cluster de Kubernetes"
    exit 1
fi

log "Conexión al cluster verificada ✓"

# Crear namespace para Falco
NAMESPACE="falco"
log "Creando namespace '$NAMESPACE'..."
kubectl create namespace $NAMESPACE --dry-run=client -o yaml | kubectl apply -f -

# Agregar el repositorio de Helm de Falco
log "Agregando repositorio de Helm de Falco..."
helm repo add falcosecurity https://falcosecurity.github.io/charts
helm repo update

# Instalar Falco usando Helm
log "Instalando Falco en el cluster..."
helm upgrade --install falco falcosecurity/falco \
    --namespace $NAMESPACE \
    --create-namespace \
    --set image.tag=0.38.2 \
    --set falcoctl.image.tag=0.8.0 \
    --set driver.kind=modern_ebpf \
    --set tty=true \
    --set falco.grpc.enabled=true \
    --set falco.grpcOutput.enabled=true \
    --set falco.httpOutput.enabled=true \
    --set falco.httpOutput.url="http://localhost:8765/" \
    --set falco.jsonOutput=true \
    --set falco.jsonIncludeOutputProperty=true \
    --set falco.logLevel=info \
    --set falco.priority=debug \
    --set falco.bufferedOutputs=false \
    --set falco.syscallEventDrops.actions="{log,alert}" \
    --set falco.syscallEventDrops.rate=0.03333 \
    --set falco.syscallEventDrops.maxBurst=1000 \
    --set resources.requests.cpu=100m \
    --set resources.requests.memory=512Mi \
    --set resources.limits.cpu=1000m \
    --set resources.limits.memory=1024Mi

# Esperar a que Falco esté listo
log "Esperando a que Falco esté listo..."
kubectl wait --for=condition=ready pod -l app.kubernetes.io/name=falco -n $NAMESPACE --timeout=300s

# Verificar el estado de Falco
log "Verificando el estado de Falco..."
kubectl get pods -n $NAMESPACE -l app.kubernetes.io/name=falco

# Mostrar logs de Falco
log "Mostrando logs recientes de Falco..."
kubectl logs -n $NAMESPACE -l app.kubernetes.io/name=falco --tail=20

log "¡Falco ha sido instalado exitosamente!"
log "Para ver los logs en tiempo real, ejecuta:"
echo -e "${BLUE}kubectl logs -f -n $NAMESPACE -l app.kubernetes.io/name=falco${NC}"

log "Para verificar las reglas cargadas:"
echo -e "${BLUE}kubectl exec -n $NAMESPACE -c falco \$(kubectl get pods -n $NAMESPACE -l app.kubernetes.io/name=falco -o jsonpath='{.items[0].metadata.name}') -- falco --list${NC}"

log "Para probar Falco, puedes ejecutar comandos sospechosos en un pod y ver las alertas."
