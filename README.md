#  Spring Boot Microservices with Nginx & MariaDB

This repository contains a containerized E-commerce microservices demo consisting of **6 Spring Boot microservices**, an **Nginx Load Balancer / API Gateway**, and a **MariaDB Database** with separate schemas and pre-seeded data.

All business endpoints are protected by JWT authentication. The **Auth Service** handles user signup and login; all other services validate JWT tokens locally without managing credentials.

---

## Architecture Diagram

```mermaid
graph TD
    Client[Client / HTTP Request] -->|Port 80| Nginx[Nginx API Gateway / Load Balancer]

    Nginx -->|/api/auth| Auth[Auth Service:8086]
    Nginx -->|/api/customers| Customer[Customer Service:8081]
    Nginx -->|/api/products| Product[Product Service:8082]
    Nginx -->|/api/inventory| Inventory[Inventory Service:8083]
    Nginx -->|/api/orders| Order[Order Service:8084]
    Nginx -->|/api/payments| Payment[Payment Service:8085]

    Auth --> MariaDB[(MariaDB Container)]
    Customer --> MariaDB
    Product --> MariaDB
    Inventory --> MariaDB
    Order --> MariaDB
    Payment --> MariaDB

    Order -.->|REST HTTP + JWT| Customer
    Order -.->|REST HTTP + JWT| Product
    Order -.->|REST HTTP + JWT| Inventory
    Order -.->|REST HTTP + JWT| Payment
```

### Microservice Domains:
1. **Auth Service (`auth-service`)**: Handles user signup and login, issues JWT tokens (`auth_db`).
2. **Customer Service (`customer-service`)**: Manages profiles (`customer_db`). Validates JWT on every request.
3. **Product Service (`product-service`)**: Manages the product catalog (`product_db`). Validates JWT on every request.
4. **Inventory Service (`inventory-service`)**: Manages stock quantities (`inventory_db`). Validates JWT on every request.
5. **Payment Service (`payment-service`)**: Simulates transaction processing (`payment_db`). Validates JWT on every request.
6. **Order Service (`order-service`)**: Orchestrates order placements. Validates JWT and propagates the token to downstream services. On placement:
   - Verifies customer exists via `customer-service`.
   - Fetches product price/details via `product-service`.
   - Deducts stock via `inventory-service`.
   - Executes payment via `payment-service`.
   - Updates order status to `COMPLETED` or `FAILED`.

---

## Authentication

### Overview

Authentication is handled by a dedicated **Auth Service**. All other services only validate JWT tokens using a shared secret -- they do not manage user credentials or issue tokens.

| Responsibility | Service |
| :--- | :--- |
| Signup, login, token issuance | Auth Service |
| JWT validation on incoming requests | Customer, Product, Inventory, Order, Payment |

### Public Endpoints (no JWT required)

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| **POST** | `/api/auth/signup` | Register a new user account |
| **POST** | `/api/auth/login` | Authenticate and receive a JWT token |

### Signup Request

```json
{
  "email": "user@example.com",
  "password": "securepassword",
  "name": "Jane Doe"
}
```

### Login Request

```json
{
  "email": "user@example.com",
  "password": "securepassword"
}
```

### Auth Response

Both signup and login return:

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "userId": 1,
  "email": "user@example.com",
  "name": "Jane Doe"
}
```

### Using the JWT Token

Include the token in the `Authorization` header for all protected endpoints:

```
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

Tokens expire after 24 hours. Requests without a valid token receive a `401 Unauthorized` response.

### JWT Secret

All services share the same JWT signing secret, configured via the `JWT_SECRET` environment variable in `docker-compose.yml`. Change this value in production.

---

## Database Seeding

A single MariaDB container is utilized, hosting six isolated databases. The schema creation and data populating are managed in `mariadb/init.sql`, which is automatically run upon container initialization.

Initial records loaded:
- **Customers**: Alice Smith, Bob Jones, Charlie Brown.
- **Products**: Developer Laptop Pro, Wireless Ergonomic Keyboard, 4K UltraWide Monitor, USB-C Adapter, Noise Cancelling Headphones.
- **Inventory**: Pre-populated stocks corresponding to all products.

The auth database starts empty; users are created via the signup endpoint.

---

## How to Run the Application

### Step 1: Build and Start

Build all services and start the containers:

```bash
./build-and-run.sh
```

Or manually:

```bash
# Build each service
for service in customer-service product-service inventory-service payment-service order-service auth-service; do
  (cd "$service" && mvn clean package -DskipTests)
done

# Start containers
sudo docker compose up -d --build
```

*(Optional: To add your user to the docker group so you don't need `sudo` in the future:)*
```bash
sudo usermod -aG docker $USER
# Log out and log back in for changes to take effect
```

### Step 2: Verify Running Services

```bash
sudo docker compose ps
```

You should see all 8 containers (6 microservices, 1 Nginx load balancer, 1 MariaDB container) running.

### Step 3: Authenticate

```bash
# Signup
curl -X POST http://localhost/api/auth/signup \
  -H "Content-Type: application/json" \
  -d '{"email":"demo@example.com","password":"password123","name":"Demo User"}'

# Login (save the token from the response)
curl -X POST http://localhost/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"demo@example.com","password":"password123"}'
```

### Step 4: Call Protected Endpoints

```bash
curl http://localhost/api/customers \
  -H "Authorization: Bearer YOUR_TOKEN_HERE"
```

---

## API Gateway Endpoints

All calls are routed through the **Nginx Load Balancer** on host port `80`.

| Method | Endpoint | Auth Required | Description |
| :--- | :--- | :---: | :--- |
| **POST** | `/api/auth/signup` | No | Register a new user |
| **POST** | `/api/auth/login` | No | Login and receive JWT |
| **GET** | `/api/customers` | Yes | Retrieve all seeded customers |
| **GET** | `/api/customers/{id}` | Yes | Retrieve specific customer details |
| **GET** | `/api/products` | Yes | Retrieve all product catalog items |
| **GET** | `/api/inventory/{productId}` | Yes | Retrieve current stock for a product |
| **GET** | `/api/orders` | Yes | Retrieve list of all orders |
| **POST** | `/api/orders` | Yes | Place a new order (triggers orchestration flow) |
| **GET** | `/api/payments` | Yes | Retrieve payment transactions |

---

## Postman Collection

Import `postman_collection.json` into Postman to test all endpoints. The collection includes:

- **Auth Service** folder with signup and login requests that automatically save the JWT token.
- All other service requests pre-configured with `Authorization: Bearer {{token}}`.

Set the `baseUrl` collection variable to `http://localhost` (default).

---

## Load Balancing & Scaling Demo

To observe Nginx load balancing requests across multiple service container replicas:

1. **Scale the Customer Service** to 2 instances:
   ```bash
   sudo docker compose up -d --scale customer-service=2
   ```

2. **Authenticate and send multiple requests** to the customer list endpoint:
   ```bash
   curl -i http://localhost/api/customers \
     -H "Authorization: Bearer YOUR_TOKEN_HERE"
   ```

3. **Check the headers**:
   Look at the `X-Handled-By` HTTP header in the responses. It contains the container hostname. You will notice it alternates between two different container IDs (e.g. `customer-service` instances), proving Nginx is successfully load-balancing requests!


## Scaling

### Method 1: Using Docker Compose Scaling (Easiest)
Because all services are connected to a shared bridge network (microservice-network), Docker has an internal DNS server that automatically load balances requests.

If you use the docker compose --scale command, Docker will spin up multiple containers for the same service definition, and their IPs will be linked under the product-service hostname.

Keep the configuration exactly as it is.
Run the scale command:
```bash
sudo docker compose up -d --scale product-service=3
```
Docker starts 3 containers. When Nginx forwards traffic to http://product-service:8082, Docker's internal DNS automatically routes requests round-robin across all 3 container IPs.

### Method 2: Explicit Nginx Upstream Configuration (Best for Nginx Load-Balancing Algorithms)
If you want Nginx to explicitly manage the load-balancing strategy (e.g. round-robin, least connections, or IP hashing) rather than relying on Docker DNS, you can define separate containers and list them individually.

Step 1: Modify `docker-compose.yml`
Define multiple distinct product service containers instead of a single one:
```yaml
  product-service-1:
    build: ./product-service
    container_name: product-service-1
    environment:
      - SPRING_DATASOURCE_URL=jdbc:mariadb://mariadb-db:3306/product_db?createDatabaseIfNotExist=true
      - SPRING_DATASOURCE_USERNAME=root
      - SPRING_DATASOURCE_PASSWORD=rootpassword
      - JWT_SECRET=ecommerce-microservices-jwt-secret-key-change-in-production
    depends_on:
      mariadb-db:
        condition: service_healthy
    networks:
      - microservice-network

  product-service-2:
    build: ./product-service
    container_name: product-service-2
    environment:
      - SPRING_DATASOURCE_URL=jdbc:mariadb://mariadb-db:3306/product_db?createDatabaseIfNotExist=true
      - SPRING_DATASOURCE_USERNAME=root
      - SPRING_DATASOURCE_PASSWORD=rootpassword
      - JWT_SECRET=ecommerce-microservices-jwt-secret-key-change-in-production
    depends_on:
      mariadb-db:
        condition: service_healthy
    networks:
      - microservice-network
```

Step 2: Modify nginx/nginx.conf
Update the product_servers upstream block to include both hosts explicitly:
```nginx
upstream product_servers {
    # Original container
    server product-service-1:8082;

    # Added container
    server product-service-2:8082;
}
```
Step 3: Run
```bash
sudo docker compose up -d --build
```

Now Nginx will manually round-robin requests between `product-service-1` and `product-service-2`.
