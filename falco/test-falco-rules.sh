#!/bin/bash

# Script para probar las reglas de Falco
# Ejecuta acciones que deberían disparar las alertas de seguridad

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

# Verificar que Falco está ejecutándose
NAMESPACE="falco"
if ! kubectl get pods -n $NAMESPACE -l app.kubernetes.io/name=falco | grep -q Running; then
    error "Falco no está ejecutándose. Ejecuta primero install-falco.sh"
    exit 1
fi

log "Iniciando pruebas de reglas de Falco..."

# Función para crear un pod de prueba
create_test_pod() {
    local pod_name="falco-test-pod"
    
    log "Creando pod de prueba: $pod_name"
    
    kubectl apply -f - <<EOF
apiVersion: v1
kind: Pod
metadata:
  name: $pod_name
  namespace: default
  labels:
    app: coffee-shop-test
spec:
  containers:
  - name: test-container
    image: ubuntu:20.04
    command: ["/bin/sleep", "3600"]
    securityContext:
      runAsUser: 0  # Ejecutar como root para disparar alertas
  restartPolicy: Never
EOF

    # Esperar a que el pod esté listo
    kubectl wait --for=condition=ready pod/$pod_name --timeout=60s
    
    echo $pod_name
}

# Función para ejecutar comandos sospechosos
run_suspicious_commands() {
    local pod_name=$1
    
    log "Ejecutando comandos sospechosos en el pod $pod_name..."
    
    # Test 1: Acceso a archivos sensibles
    log "Test 1: Intentando acceder a /etc/passwd"
    kubectl exec $pod_name -- cat /etc/passwd > /dev/null 2>&1 || true
    sleep 2
    
    # Test 2: Ejecutar comandos de red sospechosos
    log "Test 2: Intentando ejecutar netcat"
    kubectl exec $pod_name -- bash -c "apt-get update && apt-get install -y netcat" > /dev/null 2>&1 || true
    sleep 2
    
    # Test 3: Intentar escalación de privilegios
    log "Test 3: Intentando cambiar permisos con chmod"
    kubectl exec $pod_name -- bash -c "touch /tmp/testfile && chmod +s /tmp/testfile" > /dev/null 2>&1 || true
    sleep 2
    
    # Test 4: Escribir en ubicaciones sospechosas
    log "Test 4: Intentando escribir en /etc/"
    kubectl exec $pod_name -- bash -c "echo 'test' > /etc/testfile" > /dev/null 2>&1 || true
    sleep 2
    
    # Test 5: Instalar paquetes durante runtime
    log "Test 5: Intentando instalar paquetes"
    kubectl exec $pod_name -- bash -c "apt-get install -y curl" > /dev/null 2>&1 || true
    sleep 2
    
    # Test 6: Acceder a secretos de Kubernetes
    log "Test 6: Intentando acceder a secretos de Kubernetes"
    kubectl exec $pod_name -- bash -c "ls -la /var/run/secrets/kubernetes.io/" > /dev/null 2>&1 || true
    sleep 2
}

# Función para mostrar alertas de Falco
show_falco_alerts() {
    log "Mostrando alertas recientes de Falco..."
    echo -e "${BLUE}Logs de Falco de los últimos 2 minutos:${NC}"
    kubectl logs -n $NAMESPACE -l app.kubernetes.io/name=falco --since=2m | grep -E "(CRITICAL|HIGH|MEDIUM)" || echo "No se encontraron alertas en los logs recientes"
}

# Función para limpiar recursos
cleanup() {
    local pod_name=$1
    log "Limpiando recursos de prueba..."
    kubectl delete pod $pod_name --ignore-not-found=true
}

# Función principal
main() {
    log "=== Iniciando pruebas de Falco ==="
    
    # Crear pod de prueba
    pod_name=$(create_test_pod)
    
    # Ejecutar comandos sospechosos
    run_suspicious_commands $pod_name
    
    # Esperar un poco para que Falco procese los eventos
    log "Esperando 10 segundos para que Falco procese los eventos..."
    sleep 10
    
    # Mostrar alertas
    show_falco_alerts
    
    # Limpiar
    cleanup $pod_name
    
    log "=== Pruebas de Falco completadas ==="
    log "Para monitorear alertas en tiempo real, ejecuta:"
    echo -e "${BLUE}kubectl logs -f -n $NAMESPACE -l app.kubernetes.io/name=falco${NC}"
}

# Ejecutar función principal
main
