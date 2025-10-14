#!/bin/bash

set -e

echo "🚀 Starting Coffee Shop API deployment to Minikube..."

# Check if minikube is running
if ! minikube status > /dev/null 2>&1; then
    echo "❌ Minikube is not running. Please start minikube first:"
    echo "   minikube start"
    exit 1
fi

echo "✅ Minikube is running"

# Build the Docker image
echo "🔨 Building Docker image..."
docker build -t coffee-shop-api:latest .

# Load image into minikube
echo "📦 Loading image into Minikube..."
minikube image load coffee-shop-api:latest

# Apply Kubernetes manifests
echo "🚀 Deploying to Kubernetes..."

# Deploy PostgreSQL first
echo "📊 Deploying PostgreSQL..."
kubectl apply -f k8s/postgres-deployment.yaml
kubectl apply -f k8s/postgres-service.yaml

# Wait for PostgreSQL to be ready
echo "⏳ Waiting for PostgreSQL to be ready..."
kubectl wait --for=condition=ready pod -l app=postgres --timeout=300s

# Deploy the application
echo "☕ Deploying Coffee Shop API..."
kubectl apply -f k8s/app-deployment.yaml
kubectl apply -f k8s/app-service.yaml

# Deploy Prometheus
echo "📈 Deploying Prometheus..."
kubectl apply -f k8s/prometheus-config.yaml
kubectl apply -f k8s/prometheus-deployment.yaml
kubectl apply -f k8s/prometheus-service.yaml

# Deploy Grafana
echo "📊 Deploying Grafana..."
kubectl apply -f k8s/grafana-deployment.yaml
kubectl apply -f k8s/grafana-service.yaml

# Wait for deployments to be ready
echo "⏳ Waiting for deployments to be ready..."
kubectl wait --for=condition=available deployment/coffee-shop-api --timeout=300s
kubectl wait --for=condition=available deployment/prometheus --timeout=300s
kubectl wait --for=condition=available deployment/grafana --timeout=300s

# Get service URLs
echo ""
echo "🎉 Deployment completed successfully!"
echo ""
echo "📋 Service URLs:"
echo "=================="

# Get minikube IP
MINIKUBE_IP=$(minikube ip)

echo "☕ Coffee Shop API:"
echo "   http://$MINIKUBE_IP:30080"
echo "   Health check: http://$MINIKUBE_IP:30080/actuator/health"
echo "   Metrics: http://$MINIKUBE_IP:30080/actuator/prometheus"
echo "   Swagger UI: http://$MINIKUBE_IP:30080/swagger-ui.html"
echo "   API Docs: http://$MINIKUBE_IP:30080/api-docs"
echo ""

echo "📈 Prometheus:"
echo "   http://$MINIKUBE_IP:30090"
echo ""

echo "📊 Grafana:"
echo "   http://$MINIKUBE_IP:30300"
echo "   Username: admin"
echo "   Password: admin"
echo ""

echo "🔧 Useful commands:"
echo "==================="
echo "View pods: kubectl get pods"
echo "View services: kubectl get services"
echo "View logs: kubectl logs -f deployment/coffee-shop-api"
echo "Port forward: kubectl port-forward service/coffee-shop-service 8080:8080"
echo ""

echo "📝 Example API calls:"
echo "====================="
echo "# Create a product"
echo "curl -X POST http://$MINIKUBE_IP:30080/api/products \\"
echo "  -H 'Content-Type: application/json' \\"
echo "  -d '{\"name\": \"Cappuccino\", \"price\": 3.50}'"
echo ""
echo "# Create an order"
echo "curl -X POST http://$MINIKUBE_IP:30080/api/orders \\"
echo "  -H 'Content-Type: application/json' \\"
echo "  -d '{\"productId\": 1, \"quantity\": 2}'"
echo ""