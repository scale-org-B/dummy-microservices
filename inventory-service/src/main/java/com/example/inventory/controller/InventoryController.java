package com.example.inventory.controller;

import com.example.inventory.model.Inventory;
import com.example.inventory.repository.InventoryRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryRepository inventoryRepository;

    public InventoryController(InventoryRepository inventoryRepository) {
        this.inventoryRepository = inventoryRepository;
    }

    @GetMapping("/{productId}")
    public ResponseEntity<Inventory> getInventoryByProductId(@PathVariable Long productId) {
        return inventoryRepository.findByProductId(productId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/deduct")
    public ResponseEntity<Boolean> deductInventory(@RequestBody DeductRequest request) {
        return inventoryRepository.findByProductId(request.getProductId())
                .map(inventory -> {
                    if (inventory.getQuantity() >= request.getQuantity()) {
                        inventory.setQuantity(inventory.getQuantity() - request.getQuantity());
                        inventoryRepository.save(inventory);
                        return ResponseEntity.ok(true);
                    }
                    return ResponseEntity.ok(false);
                })
                .orElse(ResponseEntity.ok(false));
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
}
