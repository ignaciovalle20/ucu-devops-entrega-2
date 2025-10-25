# Kyverno - Políticas de Seguridad para Kubernetes

Este directorio contiene la configuración de Kyverno y políticas de seguridad para impedir el uso de la etiqueta `latest` en imágenes de contenedores.

## 📋 Contenido

```
kyverno/
├── README.md                           # Este archivo
├── install-kyverno.sh                  # Script para instalar Kyverno
├── disallow-latest-tag.yaml           # Política principal
├── test-policies.sh                    # Script para probar las políticas
└── examples/
    ├── bad-deployment-latest.yaml      # Ejemplo que debería fallar (usa latest)
    ├── bad-deployment-no-tag.yaml     # Ejemplo que debería fallar (sin etiqueta)
    └── good-deployment.yaml            # Ejemplo que debería pasar
```

## 🚀 Instalación

### Prerequisitos

- Kubernetes cluster funcionando
- `kubectl` configurado
- `helm` (opcional, pero recomendado)

### Paso 1: Instalar Kyverno

```bash
# Hacer ejecutable el script
chmod +x install-kyverno.sh

# Instalar Kyverno
./install-kyverno.sh
```

### Paso 2: Aplicar las políticas

```bash
kubectl apply -f disallow-latest-tag.yaml
```

### Paso 3: Probar las políticas

```bash
# Hacer ejecutable el script de pruebas
chmod +x test-policies.sh

# Ejecutar las pruebas
./test-policies.sh
```

## 📜 Políticas Implementadas

### 1. `disallow-latest-tag`

Esta política impide el uso de la etiqueta `latest` en imágenes de contenedores.

**Recursos afectados:**
- Pod
- Deployment
- StatefulSet
- DaemonSet
- Job
- CronJob

**Reglas:**
- ❌ Rechaza imágenes con etiqueta `latest` explícita
- ❌ Rechaza imágenes sin etiqueta (que implícitamente usan `latest`)
- ✅ Acepta imágenes con etiquetas específicas (ej: `nginx:1.21.6`)

### 2. `require-image-tag`

Esta política complementaria asegura que todas las imágenes tengan etiquetas específicas.

## 🧪 Ejemplos de Prueba

### Deployments que FALLARÁN ❌

```yaml
# Con etiqueta latest explícita
image: nginx:latest

# Sin etiqueta (latest implícito)
image: nginx
```

### Deployments que PASARÁN ✅

```yaml
# Con etiqueta específica
image: nginx:1.21.6-alpine
image: redis:7.0.8-alpine
image: busybox:1.35.0
```

## 🔍 Verificación y Monitoreo

### Ver políticas activas
```bash
kubectl get cpol
```

### Ver detalles de una política
```bash
kubectl describe cpol disallow-latest-tag
```

### Ver violaciones de políticas
```bash
kubectl get events --field-selector reason=PolicyViolation
```

### Ver logs de Kyverno
```bash
kubectl logs -n kyverno -l app.kubernetes.io/name=kyverno
```

### Probar un deployment (dry-run)
```bash
kubectl apply -f examples/bad-deployment-latest.yaml --dry-run=server
```

## 🛠️ Configuración Avanzada

### Cambiar modo de la política

Las políticas están configuradas en modo `enforce` (bloquean recursos). Para cambiar a modo `audit` (solo registran violaciones):

```yaml
spec:
  validationFailureAction: audit  # Cambiar de 'enforce' a 'audit'
```

### Excluir namespaces

Para excluir ciertos namespaces de las políticas:

```yaml
spec:
  rules:
  - name: check-image-tag
    match:
      any:
      - resources:
          kinds:
          - Pod
          - Deployment
    exclude:
      any:
      - resources:
          namespaces:
          - kube-system
          - kyverno
```

## 🔧 Troubleshooting

### Problema: La política no se aplica

1. Verificar que Kyverno esté funcionando:
   ```bash
   kubectl get pods -n kyverno
   ```

2. Verificar que la política esté activa:
   ```bash
   kubectl get cpol
   ```

3. Revisar logs de Kyverno:
   ```bash
   kubectl logs -n kyverno -l app.kubernetes.io/name=kyverno
   ```

### Problema: Deployment válido es rechazado

1. Verificar que la imagen tenga una etiqueta específica
2. Revisar los logs del evento de violación:
   ```bash
   kubectl get events --field-selector reason=PolicyViolation
   ```

## 📚 Recursos Adicionales

- [Documentación oficial de Kyverno](https://kyverno.io/docs/)
- [Políticas de ejemplo](https://kyverno.io/policies/)
- [Best practices para etiquetas de imágenes](https://kubernetes.io/docs/concepts/containers/images/#image-names)

## 🎯 Beneficios de esta Política

1. **Reproducibilidad**: Evita que deployments cambien comportamiento inesperadamente
2. **Seguridad**: Previene el uso de imágenes potencialmente vulnerables
3. **Trazabilidad**: Facilita el seguimiento de qué versión específica se está usando
4. **Compliance**: Cumple con mejores prácticas de DevOps y seguridad

## 🚨 Consideraciones Importantes

- Esta política afecta a **todos** los namespaces por defecto
- Los pods existentes no se ven afectados (solo nuevos deployments)
- En modo `enforce`, los deployments inválidos serán **rechazados completamente**
- Considera usar modo `audit` primero para evaluar el impacto
