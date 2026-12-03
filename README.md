# Order Platform Microservices

An advanced, production-grade Spring Boot Microservices architecture featuring Service Discovery, API Gateway, Synchronous & Asynchronous Inter-Service Communication, Circuit Breakers, Distributed Tracing, and Docker Compose orchestration.

## Architecture

| Service | Port | Description |
| :--- | :--- | :--- |
| `service-registry` | 8761 | Netflix Eureka Service Discovery Server |
| `api-gateway` | 8080 | Spring Cloud Gateway routing requests to downstream services |
| `order-service` | 8081 | Order management, Feign + Resilience4j CircuitBreaker to Inventory, Kafka Producer |
| `inventory-service` | 8082 | Stock management (check/add/reduce), Kafka Consumer for `OrderCancelledEvent` |
| `notification-service` | 8083 | Notification persistence, Kafka Consumer for `OrderPlacedEvent` |
| `common-lib` | - | Shared DTOs, Kafka Events, Exceptions, and `ApiResponse` wrapper |

### Infrastructure
- **Apache Kafka & Zookeeper**: Event-driven messaging (`order-placed-topic`, `order-cancelled-topic`)
- **Zipkin**: Distributed tracing across services (`http://localhost:9411`)

## Prerequisites
- Java 17+
- Maven 3.8+
- Docker & Docker Compose

## Build & Run

### 1. Build all modules
```bash
mvn clean package -DskipTests
```

### 2. Run with Docker Compose
```bash
docker-compose up --build
```

### 3. Run Tests
```bash
mvn test
```

## API Endpoints (via API Gateway `http://localhost:8080`)

### Inventory Service
- `POST /api/inventory` — Add/update stock
- `GET /api/inventory/check?skuCode=SKU-100&quantity=2` — Check stock availability
- `POST /api/inventory/reduce` — Reduce stock

### Order Service
- `POST /api/orders` — Place a new order
- `GET /api/orders/{orderNumber}` — Get order by order number
- `PUT /api/orders/{orderNumber}/cancel` — Cancel an order (publishes `OrderCancelledEvent`)

### Notification Service
- `GET /api/notifications` — List all sent notifications
