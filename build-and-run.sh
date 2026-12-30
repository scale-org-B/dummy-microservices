#!/usr/bin/env bash
set -e

# Change directory to script location
cd "$(dirname "$0")"

echo "================================================================="
echo "           Building 6 Spring Boot Microservices                  "
echo "================================================================="

for service in customer-service product-service inventory-service payment-service order-service auth-service; do
    echo "-----------------------------------------------------------------"
    echo " Building $service..."
    echo "-----------------------------------------------------------------"
    (cd "$service" && mvn clean package -DskipTests)
done

echo "================================================================="
echo "           Starting Docker Compose Containers                    "
echo "================================================================="

# Shut down any previous runs
sudo docker compose down --remove-orphans

# Build containers and run in background
sudo docker compose up --build -d

echo "================================================================="
echo "           Containers Successfully Launched!                     "
echo "================================================================="
echo "You can check logs with:   docker compose logs -f"
echo "Check running containers:  docker compose ps"
echo ""
echo "Exposed Nginx API Gateways:"
echo " - POST Signup:            http://localhost:80/api/auth/signup"
echo " - POST Login:             http://localhost:80/api/auth/login"
echo " - GET Customer list:      http://localhost:80/api/customers  (requires JWT)"
echo " - GET Product catalog:    http://localhost:80/api/products   (requires JWT)"
echo " - GET Inventory level:    http://localhost:80/api/inventory/1 (requires JWT)"
echo " - GET Orders history:     http://localhost:80/api/orders     (requires JWT)"
echo " - GET Payments history:   http://localhost:80/api/payments   (requires JWT)"
echo "================================================================="
