package com.example.order.controller;

import com.example.order.model.Order;
import com.example.order.repository.OrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderRepository orderRepository;
    private final RestTemplate restTemplate;

    public OrderController(OrderRepository orderRepository, RestTemplate restTemplate) {
        this.orderRepository = orderRepository;
        this.restTemplate = restTemplate;
    }

    @GetMapping
    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Order> getOrderById(@PathVariable Long id) {
        return orderRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<?> placeOrder(@RequestBody OrderRequest request) {
        // 1. Verify Customer
        String customerUrl = "http://customer-service:8081/api/customers/" + request.getCustomerId();
        try {
            restTemplate.getForEntity(customerUrl, Object.class);
        } catch (HttpClientErrorException.NotFound e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Customer with ID " + request.getCustomerId() + " not found.");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Customer service is currently unavailable: " + e.getMessage());
        }

        // 2. Fetch Product Details (to get price)
        String productUrl = "http://product-service:8082/api/products/" + request.getProductId();
        ProductDto product;
        try {
            product = restTemplate.getForObject(productUrl, ProductDto.class);
        } catch (HttpClientErrorException.NotFound e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Product with ID " + request.getProductId() + " not found.");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Product service is currently unavailable: " + e.getMessage());
        }

        if (product == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Product details could not be retrieved.");
        }

        // 3. Deduct Inventory
        String inventoryUrl = "http://inventory-service:8083/api/inventory/deduct";
        DeductRequest deductRequest = new DeductRequest(request.getProductId(), request.getQuantity());
        Boolean isStockDeducted;
        try {
            isStockDeducted = restTemplate.postForObject(inventoryUrl, deductRequest, Boolean.class);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Inventory service is currently unavailable: " + e.getMessage());
        }

        if (isStockDeducted == null || !isStockDeducted) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Insufficient inventory for Product ID " + request.getProductId());
        }

        // 4. Calculate Total Price
        BigDecimal totalPrice = product.getPrice().multiply(new BigDecimal(request.getQuantity()));

        // 5. Create Order with PENDING status
        Order order = new Order(
                request.getCustomerId(),
                request.getProductId(),
                request.getQuantity(),
                totalPrice,
                "PENDING"
        );
        order = orderRepository.save(order);

        // 6. Process Payment
        String paymentUrl = "http://payment-service:8085/api/payments";
        PaymentRequest paymentRequest = new PaymentRequest(order.getId(), totalPrice);
        try {
            PaymentDto payment = restTemplate.postForObject(paymentUrl, paymentRequest, PaymentDto.class);
            if (payment != null && "SUCCESS".equals(payment.getStatus())) {
                order.setStatus("COMPLETED");
            } else {
                order.setStatus("FAILED");
            }
        } catch (Exception e) {
            order.setStatus("FAILED");
        }

        order = orderRepository.save(order);
        return ResponseEntity.ok(order);
    }

    // Static DTO classes for Inter-service Communication
    public static class OrderRequest {
        private Long customerId;
        private Long productId;
        private Integer quantity;

        public OrderRequest() {}

        public Long getCustomerId() {
            return customerId;
        }

        public void setCustomerId(Long customerId) {
            this.customerId = customerId;
        }

        public Long getProductId() {
            return productId;
        }

        public void setProductId(Long productId) {
            this.productId = productId;
        }

        public Integer getQuantity() {
            return quantity;
        }

        public void setQuantity(Integer quantity) {
            this.quantity = quantity;
        }
    }

    public static class ProductDto {
        private Long id;
        private String name;
        private BigDecimal price;

        public ProductDto() {}

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public BigDecimal getPrice() {
            return price;
        }

        public void setPrice(BigDecimal price) {
            this.price = price;
        }
    }

    public static class DeductRequest {
        private Long productId;
        private Integer quantity;

        public DeductRequest() {}

        public DeductRequest(Long productId, Integer quantity) {
            this.productId = productId;
            this.quantity = quantity;
        }

        public Long getProductId() {
            return productId;
        }

        public void setProductId(Long productId) {
            this.productId = productId;
        }

        public Integer getQuantity() {
            return quantity;
        }

        public void setQuantity(Integer quantity) {
            this.quantity = quantity;
        }
    }

    public static class PaymentRequest {
        private Long orderId;
        private BigDecimal amount;

        public PaymentRequest() {}

        public PaymentRequest(Long orderId, BigDecimal amount) {
            this.orderId = orderId;
            this.amount = amount;
        }

        public Long getOrderId() {
            return orderId;
        }

        public void setOrderId(Long orderId) {
            this.orderId = orderId;
        }

        public BigDecimal getAmount() {
            return amount;
        }

        public void setAmount(BigDecimal amount) {
            this.amount = amount;
        }
    }

    public static class PaymentDto {
        private Long id;
        private String status;
        private String transactionId;

        public PaymentDto() {}

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public String getTransactionId() {
            return transactionId;
        }

        public void setTransactionId(String transactionId) {
            this.transactionId = transactionId;
        }
    }
}
