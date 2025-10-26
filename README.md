# Coffee Shop Order Management API

A Spring Boot REST API for managing coffee shop orders with real-time monitoring and alerting capabilities, deployed on Kubernetes with Prometheus and Grafana.

## 🏗️ Architecture

- **Backend**: Spring Boot 3.2 with Java 17
- **Database**: PostgreSQL 15
- **Monitoring**: Prometheus + Grafana
- **Alerting**: Alertmanager + MailHog
- **Containerization**: Docker
- **Orchestration**: Kubernetes (Minikube)
- **Metrics**: Micrometer + Prometheus

## 📋 Features

- ✅ CRUD operations for orders with customer information
- ✅ Complete order lifecycle management (NEW → IN_PROGRESS → READY → DELIVERED)
- ✅ Real-time monitoring with Prometheus metrics
- ✅ Custom business metrics (orders created & delivered)
- ✅ Automated alerting with email notifications
- ✅ MailHog for local email testing (no SMTP credentials needed)
- ✅ Grafana dashboards for visualization
- ✅ JVM memory monitoring
- ✅ HTTP request rate and latency tracking
- ✅ Health checks and readiness probes
- ✅ Kubernetes deployment ready
- ✅ 5-second metric scraping interval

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

### 2. Get Minikube IP
```bash
export MINIKUBE_IP=$(minikube ip)
echo "Minikube IP: $MINIKUBE_IP"
```

> **Note**: In all commands below, replace `MINIKUBE_IP` with your actual Minikube IP address (e.g., `192.168.49.2`)

### 3. Deploy the Application
```bash
./deploy.sh
```

The script will:
- Build the Docker image
- Load it into Minikube
- Deploy all Kubernetes resources
- Display access URLs

### 4. Access the Services

After deployment, you'll get URLs like:
- **Coffee Shop API**: http://192.168.49.2:30080
- **Prometheus**: http://192.168.49.2:30090
- **Grafana**: http://192.168.49.2:30300 (admin/admin)
- **Alertmanager**: http://192.168.49.2:30093
- **MailHog**: http://192.168.49.2:30025 (Email inbox for alerts)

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

# Deploy alerting (Alertmanager + MailHog)
kubectl apply -f k8s/alertmanager-config.yaml
kubectl apply -f k8s/alertmanager-deployment.yaml
kubectl apply -f k8s/mailhog-deployment.yaml
```

## 📚 API Documentation

### Orders

#### Create Order
```bash
curl -X POST http://MINIKUBE_IP:30080/api/orders \
  -H 'Content-Type: application/json' \
  -d '{
    "customerName": "Ana",
    "drink": "latte",
    "quantity": 2
  }'
```

#### Get All Orders
```bash
curl http://MINIKUBE_IP:30080/api/orders
```

#### Get Order by ID
```bash
curl http://MINIKUBE_IP:30080/api/orders/1
```

#### Update Order Status
```bash
curl -X PATCH http://MINIKUBE_IP:30080/api/orders/1/status/IN_PROGRESS
```

Available statuses: `NEW`, `IN_PROGRESS`, `READY`, `DELIVERED`, `CANCELED`

#### Delete Order
```bash
curl -X DELETE http://MINIKUBE_IP:30080/api/orders/1
```

## 📊 Monitoring

### Prometheus Metrics

The application exposes metrics at `/actuator/prometheus`:

#### Custom Coffee Shop Metrics
- `coffee_orders_total`: Total number of coffee orders created (counter)
  - *Note: Micrometer automatically renames `coffee_orders_created_total` to `coffee_orders_total`*
- `coffee_orders_delivered_total`: Total number of coffee orders delivered (counter)

#### JVM Metrics
- `jvm_memory_used_bytes`: JVM memory usage by area (heap/non-heap)
- `jvm_memory_max_bytes`: Maximum JVM memory available
- `jvm_threads_live`: Current number of live threads

#### HTTP Metrics
- `http_server_requests_seconds_count`: Total HTTP requests count
- `http_server_requests_seconds_sum`: Total time spent processing requests
- `http_server_requests_seconds_bucket`: Request duration histogram

### Grafana Setup

1. Access Grafana at http://MINIKUBE_IP:30300
2. Login with admin/admin
3. The dashboard is pre-configured with the following panels:
   - **Total Orders Created**: Real-time counter of created orders
   - **Total Orders Delivered**: Real-time counter of delivered orders
   - **JVM Memory Usage**: Heap memory usage visualization
   - **HTTP Request Rate (RPS)**: Requests per second by endpoint
   - **HTTP Response Time (Latency)**: P50 and P95 percentiles
   - **Order Creation Rate**: Orders created per second
   - **Order Delivery Rate**: Orders delivered per second

### Alert Rules

Prometheus is configured with alert rules that trigger email notifications via Alertmanager:

- **HighOrderVolume**: Triggers when more than 5 orders are created in the last 3 minutes
  - **Expression**: `increase(coffee_orders_total[3m]) > 5`
  - **Duration**: Fires after 30 seconds of threshold exceeded
  - **Severity**: Warning
  - **View Alerts**: http://MINIKUBE_IP:30090/alerts

When an alert fires, Alertmanager sends an HTML email to MailHog, which can be viewed at http://MINIKUBE_IP:30025

#### Email Notifications

The system uses **MailHog** as a local SMTP server for testing alerts:
- **MailHog UI**: http://MINIKUBE_IP:30025 - View all alert emails in a web interface
- **Alertmanager UI**: http://MINIKUBE_IP:30093 - Manage and silence alerts
- **Email Format**: HTML emails with color-coded alerts (red for firing, green for resolved)

Email alerts include:
- Alert name and status (FIRING/RESOLVED)
- Severity level
- Summary and detailed description
- Timestamp when the alert started
- Automatic HTML formatting with the Coffee Shop theme

### Scraping Configuration

Prometheus scrapes metrics every **5 seconds** from the Coffee Shop API endpoint.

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
│   │   └── Order.java
│   ├── repository/
│   │   └── OrderRepository.java
│   ├── service/
│   │   ├── OrderService.java
│   │   └── OrderMonitoringService.java
│   ├── controller/
│   │   └── OrderController.java
│   └── config/
│       └── MetricsConfig.java
├── src/main/resources/
│   └── application.yml
├── k8s/
│   ├── postgres-*.yaml
│   ├── app-*.yaml
│   ├── prometheus-*.yaml
│   ├── grafana-*.yaml
│   ├── alertmanager-*.yaml
│   └── mailhog-deployment.yaml
├── grafana-dashboard.json
├── Dockerfile
├── docker-compose.yml
├── pom.xml
├── deploy.sh
└── README.md
```

## 🧪 Testing the Alert System

To test the monitoring and alerting:

### 1. Create Orders

Create a single order:
```bash
curl -X POST http://MINIKUBE_IP:30080/api/orders \
  -H 'Content-Type: application/json' \
  -d '{
    "customerName": "Ana García",
    "drink": "Cappuccino",
    "quantity": 2
  }'
```

### 2. Trigger the Alert

Create more than 5 orders in 3 minutes to trigger the `HighOrderVolume` alert:
```bash
for i in {1..6}; do
  curl -X POST http://MINIKUBE_IP:30080/api/orders \
    -H 'Content-Type: application/json' \
    -d '{
      "customerName": "Test Customer '$i'",
      "drink": "Latte",
      "quantity": 1
    }'
  sleep 2
done
```

### 3. Check the Alert

Wait 30-60 seconds and check Prometheus alerts: http://MINIKUBE_IP:30090/alerts

You should see the `HighOrderVolume` alert in **firing** state (red).

### 4. Update Order Status

Update an order to DELIVERED to track the delivery metric:
```bash
# First, get the order ID from the list
curl http://MINIKUBE_IP:30080/api/orders

# Then update its status
curl -X PATCH http://MINIKUBE_IP:30080/api/orders/1/status/DELIVERED
```

### 5. View Metrics in Grafana

Open Grafana at http://MINIKUBE_IP:30300 and check:
- **Total Orders Created** panel - Should show the count increasing
- **Total Orders Delivered** panel - Should increment after status update
- **Order Creation Rate** graph - Should show spikes during order creation
- **HTTP Request Rate** - Shows API traffic

### 6. Check Alert Email

After triggering the alert, open **MailHog** at http://MINIKUBE_IP:30025 to see the alert email:
- Beautiful HTML email with Coffee Shop branding
- Red background for FIRING alerts
- Complete alert details (name, severity, description, timestamp)
- No real email server needed - perfect for local testing!

### Example: Full Order Lifecycle

```bash
# 1. Create an order
ORDER_RESPONSE=$(curl -s -X POST http://MINIKUBE_IP:30080/api/orders \
  -H 'Content-Type: application/json' \
  -d '{
    "customerName": "María López",
    "drink": "Espresso",
    "quantity": 1
  }')

ORDER_ID=$(echo $ORDER_RESPONSE | jq -r '.id')

# 2. Mark as in progress
curl -X PATCH http://MINIKUBE_IP:30080/api/orders/$ORDER_ID/status/IN_PROGRESS

# 3. Mark as ready
curl -X PATCH http://MINIKUBE_IP:30080/api/orders/$ORDER_ID/status/READY

# 4. Mark as delivered (increments delivered metric)
curl -X PATCH http://MINIKUBE_IP:30080/api/orders/$ORDER_ID/status/DELIVERED
```

## 🚀 Scaling

The application supports horizontal scaling:

```bash
kubectl scale deployment coffee-shop-api --replicas=3
```

## 📧 Alert System Architecture

The project includes a complete alerting system with email notifications:

```
Coffee Shop API → Prometheus → Alertmanager → MailHog
                     ↓
                  Grafana
```

### Components

1. **Prometheus**: 
   - Scrapes metrics every 5 seconds
   - Evaluates alert rules
   - Sends alerts to Alertmanager

2. **Alertmanager**:
   - Receives alerts from Prometheus
   - Groups and deduplicates alerts
   - Formats and sends email notifications
   - Provides UI for managing alerts (silencing, inhibition)

3. **MailHog**:
   - Local SMTP server for testing
   - Captures all outgoing emails
   - Provides web UI to view emails
   - No real email credentials needed

### How It Works

1. When more than 5 orders are created in 3 minutes:
   - Prometheus detects the condition
   - After 30 seconds, the alert enters "pending" state
   - Prometheus sends the alert to Alertmanager

2. Alertmanager processes the alert:
   - Formats it as an HTML email with Coffee Shop branding
   - Sends it via SMTP to MailHog (mailhog-service:1025)
   - Email includes: alert name, status, severity, description, timestamp

3. View the email:
   - Open MailHog UI: http://MINIKUBE_IP:30025
   - See beautiful HTML emails with red/green color coding
   - Perfect for local testing without real email setup

### Configuration Files

- `k8s/prometheus-config.yaml`: Alert rules and Alertmanager connection
- `k8s/alertmanager-config.yaml`: Email templates and SMTP settings
- `k8s/alertmanager-deployment.yaml`: Alertmanager deployment
- `k8s/mailhog-deployment.yaml`: MailHog SMTP server and UI

## 🔒 Security Notes
- Database credentials are hardcoded for simplicity


