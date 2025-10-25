#!/bin/bash

# Script de gestión de Falco
# Proporciona comandos útiles para administrar Falco en el cluster

set -e

# Colores para output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

NAMESPACE="falco"

# Función para mostrar ayuda
show_help() {
    echo -e "${BLUE}Falco Management Script${NC}"
    echo ""
    echo "Uso: $0 [COMANDO]"
    echo ""
    echo "Comandos disponibles:"
    echo "  install     - Instalar Falco en el cluster"
    echo "  uninstall   - Desinstalar Falco del cluster"
    echo "  status      - Mostrar estado de Falco"
    echo "  logs        - Mostrar logs de Falco"
    echo "  alerts      - Mostrar solo alertas de seguridad"
    echo "  rules       - Listar reglas cargadas"
    echo "  test        - Ejecutar pruebas de reglas"
    echo "  restart     - Reiniciar Falco"
    echo "  config      - Mostrar configuración actual"
    echo "  update      - Actualizar reglas personalizadas"
    echo "  help        - Mostrar esta ayuda"
    echo ""
    echo "Ejemplos:"
    echo "  $0 install"
    echo "  $0 logs -f    # Logs en tiempo real"
    echo "  $0 alerts     # Solo alertas de seguridad"
}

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

# Verificar prerrequisitos
check_prerequisites() {
    if ! command -v kubectl &> /dev/null; then
        error "kubectl no está instalado"
        exit 1
    fi
    
    if ! kubectl cluster-info &> /dev/null; then
        error "No se puede conectar al cluster de Kubernetes"
        exit 1
    fi
}

# Instalar Falco
install_falco() {
    log "Instalando Falco..."
    ./install-falco.sh
}

# Desinstalar Falco
uninstall_falco() {
    log "Desinstalando Falco..."
    
    if helm list -n $NAMESPACE | grep -q falco; then
        helm uninstall falco -n $NAMESPACE
        log "Falco desinstalado con Helm"
    fi
    
    if kubectl get namespace $NAMESPACE &> /dev/null; then
        kubectl delete namespace $NAMESPACE
        log "Namespace $NAMESPACE eliminado"
    fi
    
    log "Falco desinstalado completamente"
}

# Mostrar estado de Falco
show_status() {
    log "Estado de Falco:"
    echo ""
    
    if kubectl get namespace $NAMESPACE &> /dev/null; then
        echo -e "${BLUE}Namespace:${NC}"
        kubectl get namespace $NAMESPACE
        echo ""
        
        echo -e "${BLUE}Pods:${NC}"
        kubectl get pods -n $NAMESPACE
        echo ""
        
        echo -e "${BLUE}Services:${NC}"
        kubectl get services -n $NAMESPACE
        echo ""
        
        echo -e "${BLUE}ConfigMaps:${NC}"
        kubectl get configmaps -n $NAMESPACE
    else
        warn "Falco no está instalado (namespace $NAMESPACE no existe)"
    fi
}

# Mostrar logs de Falco
show_logs() {
    local follow_flag=""
    if [[ "$1" == "-f" ]]; then
        follow_flag="-f"
        log "Mostrando logs de Falco en tiempo real (Ctrl+C para salir)..."
    else
        log "Mostrando logs recientes de Falco..."
    fi
    
    kubectl logs $follow_flag -n $NAMESPACE -l app.kubernetes.io/name=falco
}

# Mostrar solo alertas de seguridad
show_alerts() {
    log "Mostrando alertas de seguridad de Falco..."
    kubectl logs -n $NAMESPACE -l app.kubernetes.io/name=falco --since=1h | \
        grep -E "(CRITICAL|HIGH|MEDIUM|LOW)" | \
        tail -20
}

# Listar reglas cargadas
list_rules() {
    log "Listando reglas cargadas en Falco..."
    
    local pod_name=$(kubectl get pods -n $NAMESPACE -l app.kubernetes.io/name=falco -o jsonpath='{.items[0].metadata.name}')
    
    if [[ -n "$pod_name" ]]; then
        kubectl exec -n $NAMESPACE -c falco $pod_name -- falco --list
    else
        error "No se encontró ningún pod de Falco ejecutándose"
    fi
}

# Ejecutar pruebas
run_tests() {
    log "Ejecutando pruebas de reglas de Falco..."
    ./test-falco-rules.sh
}

# Reiniciar Falco
restart_falco() {
    log "Reiniciando Falco..."
    kubectl rollout restart daemonset/falco -n $NAMESPACE
    kubectl rollout status daemonset/falco -n $NAMESPACE
    log "Falco reiniciado exitosamente"
}

# Mostrar configuración
show_config() {
    log "Configuración actual de Falco:"
    echo ""
    
    echo -e "${BLUE}ConfigMaps:${NC}"
    kubectl get configmaps -n $NAMESPACE -o wide
    echo ""
    
    if kubectl get configmap falco -n $NAMESPACE &> /dev/null; then
        echo -e "${BLUE}Configuración principal:${NC}"
        kubectl get configmap falco -n $NAMESPACE -o yaml
    fi
}

# Actualizar reglas personalizadas
update_rules() {
    log "Actualizando reglas personalizadas..."
    
    if [[ -f "custom-rules.yaml" ]]; then
        kubectl create configmap falco-custom-rules \
            --from-file=custom-rules.yaml \
            -n $NAMESPACE \
            --dry-run=client -o yaml | kubectl apply -f -
        
        restart_falco
        log "Reglas personalizadas actualizadas"
    else
        error "Archivo custom-rules.yaml no encontrado"
    fi
}

# Función principal
main() {
    check_prerequisites
    
    case "${1:-help}" in
        install)
            install_falco
            ;;
        uninstall)
            uninstall_falco
            ;;
        status)
            show_status
            ;;
        logs)
            show_logs "$2"
            ;;
        alerts)
            show_alerts
            ;;
        rules)
            list_rules
            ;;
        test)
            run_tests
            ;;
        restart)
            restart_falco
            ;;
        config)
            show_config
            ;;
        update)
            update_rules
            ;;
        help|--help|-h)
            show_help
            ;;
        *)
            error "Comando desconocido: $1"
            echo ""
            show_help
            exit 1
            ;;
    esac
}

# Ejecutar función principal con todos los argumentos
main "$@"
