# Coffee Shop Order Management API

A Spring Boot REST API for managing coffee shop orders with real-time monitoring and alerting capabilities, deployed on Kubernetes with Prometheus and Grafana.

## 🏗️ Architecture

- **Backend**: Spring Boot 3.2 with Java 17
- **Database**: PostgreSQL 15
- **Monitoring**: Prometheus + Grafana
- **API Documentation**: Swagger/OpenAPI 3
- **Containerization**: Docker
- **Orchestration**: Kubernetes (Minikube)
- **Metrics**: Micrometer + Prometheus

## 📋 Features

- ✅ CRUD operations for products (create, read, update, delete)
- ✅ Order management with tracking
- ✅ Real-time monitoring with Prometheus metrics
- ✅ Alert system for high order volume (>10 orders per product in 5 minutes)
- ✅ Grafana dashboards for visualization
- ✅ Interactive API documentation with Swagger UI
- ✅ Health checks and readiness probes
- ✅ Horizontal scaling support

## 🚀 Prerequisites

- Java 17+
- Maven 3.6+
- Docker
- Minikube
- kubectl

## 📦 Quick Start

### 1. Start Minikube
```bash
minikube start
```

### 2. Deploy the Application
```bash
./deploy.sh
```

The script will:
- Build the Docker image
- Load it into Minikube
- Deploy all Kubernetes resources
- Display access URLs

### 3. Access the Services

After deployment, you'll get URLs like:
- **Coffee Shop API**: http://192.168.49.2:30080
- **Swagger UI**: http://192.168.49.2:30080/swagger-ui.html
- **API Docs**: http://192.168.49.2:30080/api-docs
- **Prometheus**: http://192.168.49.2:30090
- **Grafana**: http://192.168.49.2:30300 (admin/admin)

## 🔧 Manual Deployment

If you prefer manual deployment:

```bash
# Build and load image
docker build -t coffee-shop-api:latest .
minikube image load coffee-shop-api:latest

# Deploy PostgreSQL
kubectl apply -f k8s/postgres-deployment.yaml
kubectl apply -f k8s/postgres-service.yaml

# Wait for PostgreSQL
kubectl wait --for=condition=ready pod -l app=postgres --timeout=300s

# Deploy application
kubectl apply -f k8s/app-deployment.yaml
kubectl apply -f k8s/app-service.yaml

# Deploy monitoring
kubectl apply -f k8s/prometheus-config.yaml
kubectl apply -f k8s/prometheus-deployment.yaml
kubectl apply -f k8s/prometheus-service.yaml
kubectl apply -f k8s/grafana-deployment.yaml
kubectl apply -f k8s/grafana-service.yaml
```

## 📚 API Documentation

### Swagger UI

La documentación interactiva de la API está disponible en Swagger UI:
- **URL**: http://MINIKUBE_IP:30080/swagger-ui.html
- **API Docs JSON**: http://MINIKUBE_IP:30080/api-docs

### Products

#### Create Product
```bash
curl -X POST http://MINIKUBE_IP:30080/api/products \
  -H 'Content-Type: application/json' \
  -d '{"name": "Cappuccino", "price": 3.50}'
```

#### Get All Products
```bash
curl http://MINIKUBE_IP:30080/api/products
```

#### Get Product by ID
```bash
curl http://MINIKUBE_IP:30080/api/products/1
```

#### Update Product
```bash
curl -X PUT http://MINIKUBE_IP:30080/api/products/1 \
  -H 'Content-Type: application/json' \
  -d '{"name": "Large Cappuccino", "price": 4.00}'
```

#### Delete Product
```bash
curl -X DELETE http://MINIKUBE_IP:30080/api/products/1
```

### Orders

#### Create Order
```bash
curl -X POST http://MINIKUBE_IP:30080/api/orders \
  -H 'Content-Type: application/json' \
  -d '{"productId": 1, "quantity": 2}'
```

#### Get All Orders
```bash
curl http://MINIKUBE_IP:30080/api/orders
```

#### Get Orders by Product
```bash
curl http://MINIKUBE_IP:30080/api/orders/product/1
```

## 📊 Monitoring

### Prometheus Metrics

The application exposes metrics at `/actuator/prometheus`:

- `orders_total`: Total number of orders (counter)
- `orders_per_product_5min`: Orders per product in last 5 minutes (gauge)
- `order_threshold_exceeded`: Number of threshold violations (counter)

### Grafana Setup

1. Access Grafana at http://MINIKUBE_IP:30300
2. Login with admin/admin
3. Add Prometheus data source:
   - URL: http://prometheus-service:9090
   - Access: Server (default)
4. Import dashboard or create custom panels

### Alert Rules

Prometheus is configured with alert rules:
- **HighOrderVolume**: Triggers when a product has >10 orders in 5 minutes

## 🐳 Local Development

### Using Docker Compose

```bash
docker-compose up -d
```

Access the API at http://localhost:8080

### Using Maven

```bash
# Start PostgreSQL first
docker run -d --name postgres \
  -e POSTGRES_DB=coffeeshop \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=postgres \
  -p 5432:5432 postgres:15

# Run the application
mvn spring-boot:run
```

## 🔍 Troubleshooting

### Check Pod Status
```bash
kubectl get pods
kubectl describe pod POD_NAME
```

### View Logs
```bash
kubectl logs -f deployment/coffee-shop-api
kubectl logs -f deployment/postgres
```

### Check Services
```bash
kubectl get services
kubectl get endpoints
```

### Port Forward for Local Access
```bash
kubectl port-forward service/coffee-shop-service 8080:8080
```

## 📁 Project Structure

```
├── src/main/java/com/coffeeshop/
│   ├── CoffeeShopApplication.java
│   ├── model/
│   │   ├── Product.java
│   │   └── Order.java
│   ├── repository/
│   │   ├── ProductRepository.java
│   │   └── OrderRepository.java
│   ├── service/
│   │   ├── ProductService.java
│   │   ├── OrderService.java
│   │   └── OrderMonitoringService.java
│   ├── controller/
│   │   ├── ProductController.java
│   │   └── OrderController.java
│   └── config/
│       ├── MetricsConfig.java
│       └── SchedulingConfig.java
├── src/main/resources/
│   └── application.yml
├── k8s/
│   ├── postgres-*.yaml
│   ├── app-*.yaml
│   ├── prometheus-*.yaml
│   └── grafana-*.yaml
├── Dockerfile
├── docker-compose.yml
├── pom.xml
├── deploy.sh
└── README.md
```

## 🧪 Testing the Alert System

To test the monitoring and alerting:

1. Create a product:
```bash
curl -X POST http://MINIKUBE_IP:30080/api/products \
  -H 'Content-Type: application/json' \
  -d '{"name": "Test Coffee", "price": 2.50}'
```

2. Create multiple orders quickly (more than 10):
```bash
for i in {1..15}; do
  curl -X POST http://MINIKUBE_IP:30080/api/orders \
    -H 'Content-Type: application/json' \
    -d '{"productId": 1, "quantity": 1}'
  sleep 1
done
```

3. Check Prometheus for alerts: http://MINIKUBE_IP:30090/alerts

## 🚀 Scaling

The application supports horizontal scaling:

```bash
kubectl scale deployment coffee-shop-api --replicas=3
```

## 🔒 Security Notes

- This is a demo application with basic security
- In production, add authentication, HTTPS, and proper secrets management
- Database credentials are hardcoded for simplicity

## 📝 License

This project is for educational purposes.
