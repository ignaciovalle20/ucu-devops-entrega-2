# Falco - Seguridad en Tiempo Real para Kubernetes

Falco es una herramienta de seguridad en tiempo real que detecta comportamientos anómalos en aplicaciones, contenedores, hosts y redes de Kubernetes.

## 📋 Tabla de Contenidos

- [¿Qué es Falco?](#qué-es-falco)
- [Instalación](#instalación)
- [Configuración](#configuración)
- [Reglas Personalizadas](#reglas-personalizadas)
- [Monitoreo y Alertas](#monitoreo-y-alertas)
- [Pruebas](#pruebas)
- [Troubleshooting](#troubleshooting)

## 🛡️ ¿Qué es Falco?

Falco es un proyecto de la CNCF (Cloud Native Computing Foundation) que proporciona:

- **Detección de amenazas en tiempo real**: Monitorea syscalls del kernel Linux
- **Reglas flexibles**: Sistema de reglas basado en YAML para definir comportamientos sospechosos
- **Integración nativa con Kubernetes**: Comprende el contexto de contenedores y pods
- **Múltiples salidas**: Logs, webhooks, gRPC, HTTP, etc.

### Casos de Uso

- Detección de acceso no autorizado a archivos sensibles
- Identificación de escalación de privilegios
- Monitoreo de actividad de red sospechosa
- Detección de modificaciones de configuración críticas
- Alertas sobre ejecución de comandos maliciosos

## 🚀 Instalación

### Prerrequisitos

- Kubernetes cluster funcionando
- `kubectl` configurado
- `helm` instalado (se instala automáticamente si no está presente)

### Instalación Automática

```bash
# Ejecutar el script de instalación
./install-falco.sh
```

### Instalación Manual

```bash
# Agregar repositorio de Helm
helm repo add falcosecurity https://falcosecurity.github.io/charts
helm repo update

# Crear namespace
kubectl create namespace falco

# Instalar Falco
helm install falco falcosecurity/falco \
    --namespace falco \
    --set driver.kind=modern_ebpf \
    --set tty=true \
    --set falco.grpc.enabled=true \
    --set falco.grpcOutput.enabled=true \
    --set falco.httpOutput.enabled=true \
    --set falco.jsonOutput=true
```

### Verificar Instalación

```bash
# Verificar que los pods están ejecutándose
kubectl get pods -n falco

# Ver logs de Falco
kubectl logs -n falco -l app.kubernetes.io/name=falco
```

## ⚙️ Configuración

### Archivo de Configuración Principal

El archivo `falco-config.yaml` contiene la configuración principal de Falco:

```yaml
# Configuración de salida JSON
json_output: true
json_include_output_property: true

# Nivel de log
log_level: info

# Configuración de salidas
http_output:
  enabled: true
  url: "http://localhost:8765/"

grpc:
  enabled: true
  bind_address: "0.0.0.0:5060"
```

### Aplicar Configuración Personalizada

```bash
# Crear ConfigMap con la configuración personalizada
kubectl create configmap falco-config \
    --from-file=falco-config.yaml \
    -n falco

# Reiniciar Falco para aplicar cambios
kubectl rollout restart daemonset/falco -n falco
```

## 📜 Reglas Personalizadas

### Estructura de Reglas

Las reglas de Falco siguen esta estructura:

```yaml
- rule: Nombre de la Regla
  desc: Descripción de lo que detecta
  condition: condición_booleana_que_define_cuando_disparar
  output: mensaje_de_salida_con_campos_dinámicos
  priority: CRITICAL|HIGH|MEDIUM|LOW
  tags: [tag1, tag2, tag3]
```

### Reglas Específicas para Coffee Shop

El archivo `custom-rules.yaml` incluye reglas específicas para nuestra aplicación:

#### 1. Acceso a Archivos Sensibles
```yaml
- rule: Coffee Shop Sensitive File Access
  desc: Detecta acceso a archivos sensibles
  condition: >
    coffee_shop_containers and
    open_read and
    sensitive_coffee_shop_files
  priority: HIGH
```

#### 2. Ejecución de Comandos Sospechosos
```yaml
- rule: Coffee Shop Suspicious Command Execution
  desc: Detecta comandos potencialmente maliciosos
  condition: >
    coffee_shop_containers and
    spawned_process and
    proc.name in (nc, netcat, nmap, wget, curl)
  priority: HIGH
```

#### 3. Escalación de Privilegios
```yaml
- rule: Coffee Shop Privilege Escalation
  desc: Detecta intentos de escalación de privilegios
  condition: >
    coffee_shop_containers and
    spawned_process and
    proc.name in (sudo, su, passwd)
  priority: CRITICAL
```

### Aplicar Reglas Personalizadas

```bash
# Crear ConfigMap con reglas personalizadas
kubectl create configmap falco-custom-rules \
    --from-file=custom-rules.yaml \
    -n falco

# Actualizar Falco para usar las reglas personalizadas
helm upgrade falco falcosecurity/falco \
    --namespace falco \
    --set-file customRules.custom-rules\\.yaml=custom-rules.yaml
```

## 📊 Monitoreo y Alertas

### Ver Logs en Tiempo Real

```bash
# Logs en tiempo real
kubectl logs -f -n falco -l app.kubernetes.io/name=falco

# Filtrar solo alertas de alta prioridad
kubectl logs -f -n falco -l app.kubernetes.io/name=falco | grep -E "(CRITICAL|HIGH)"
```

### Formato de Alertas

Las alertas de Falco incluyen información detallada:

```json
{
  "output": "Acceso sospechoso a archivo sensible en Coffee Shop (user=root command=cat /etc/passwd file=/etc/passwd container=coffee-shop-api image=coffee-shop-api:latest)",
  "priority": "High",
  "rule": "Coffee Shop Sensitive File Access",
  "time": "2025-10-21T10:30:00.000000000Z",
  "output_fields": {
    "container.name": "coffee-shop-api",
    "container.image.repository": "coffee-shop-api",
    "fd.name": "/etc/passwd",
    "proc.cmdline": "cat /etc/passwd",
    "user.name": "root"
  }
}
```

### Integración con Sistemas de Monitoreo

#### Prometheus + Grafana

```bash
# Instalar Falco Exporter para Prometheus
helm install falco-exporter falcosecurity/falco-exporter \
    --namespace falco \
    --set falco.grpcUnixSocketPath=/var/run/falco/falco.sock
```

#### Webhook para Slack/Teams

```yaml
# Configurar webhook en falco-config.yaml
http_output:
  enabled: true
  url: "https://hooks.slack.com/services/YOUR/SLACK/WEBHOOK"
```

## 🧪 Pruebas

### Ejecutar Pruebas Automatizadas

```bash
# Ejecutar el script de pruebas
./test-falco-rules.sh
```

Este script:
1. Crea un pod de prueba
2. Ejecuta comandos que deberían disparar alertas
3. Muestra las alertas generadas
4. Limpia los recursos de prueba

### Pruebas Manuales

#### Probar Acceso a Archivos Sensibles

```bash
# Crear un pod de prueba
kubectl run test-pod --image=ubuntu:20.04 --command -- sleep 3600

# Ejecutar comando sospechoso
kubectl exec test-pod -- cat /etc/passwd

# Ver alertas en Falco
kubectl logs -n falco -l app.kubernetes.io/name=falco --tail=10
```

#### Probar Escalación de Privilegios

```bash
# Intentar cambiar permisos
kubectl exec test-pod -- chmod +s /tmp/testfile

# Intentar usar sudo
kubectl exec test-pod -- sudo whoami
```

### Verificar Reglas Cargadas

```bash
# Listar todas las reglas cargadas
kubectl exec -n falco -c falco \
    $(kubectl get pods -n falco -l app.kubernetes.io/name=falco -o jsonpath='{.items[0].metadata.name}') \
    -- falco --list
```

## 🔧 Troubleshooting

### Problemas Comunes

#### 1. Falco no inicia

```bash
# Verificar logs de inicio
kubectl logs -n falco -l app.kubernetes.io/name=falco

# Verificar que el driver está cargado
kubectl exec -n falco -c falco \
    $(kubectl get pods -n falco -l app.kubernetes.io/name=falco -o jsonpath='{.items[0].metadata.name}') \
    -- falco --version
```

#### 2. No se generan alertas

```bash
# Verificar que las reglas están cargadas
kubectl exec -n falco -c falco \
    $(kubectl get pods -n falco -l app.kubernetes.io/name=falco -o jsonpath='{.items[0].metadata.name}') \
    -- falco --list | grep "Coffee Shop"

# Verificar configuración
kubectl get configmap -n falco
```

#### 3. Demasiadas alertas (falsos positivos)

- Ajustar las condiciones de las reglas en `custom-rules.yaml`
- Agregar excepciones para procesos legítimos
- Modificar la prioridad de las reglas

#### 4. Driver no compatible

```bash
# Cambiar a driver eBPF moderno
helm upgrade falco falcosecurity/falco \
    --namespace falco \
    --set driver.kind=modern_ebpf
```

### Comandos Útiles

```bash
# Estado de Falco
kubectl get all -n falco

# Configuración actual
kubectl get configmap -n falco -o yaml

# Logs detallados
kubectl logs -n falco -l app.kubernetes.io/name=falco --previous

# Reiniciar Falco
kubectl rollout restart daemonset/falco -n falco

# Desinstalar Falco
helm uninstall falco -n falco
kubectl delete namespace falco
```

## 📚 Recursos Adicionales

- [Documentación oficial de Falco](https://falco.org/docs/)
- [Reglas predeterminadas](https://github.com/falcosecurity/rules)
- [Ejemplos de reglas personalizadas](https://github.com/falcosecurity/contrib)
- [Falco en la CNCF](https://www.cncf.io/projects/falco/)

## 🤝 Contribuir

Para contribuir con nuevas reglas o mejoras:

1. Modifica `custom-rules.yaml`
2. Prueba las reglas con `test-falco-rules.sh`
3. Documenta los cambios en este README
4. Crea un pull request

---

**Nota**: Falco es una herramienta poderosa que puede generar muchas alertas. Es importante ajustar las reglas según tu entorno específico para minimizar los falsos positivos.
