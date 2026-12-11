
package com.example.villora.controller;

import com.example.villora.entity.Owner;
import com.example.villora.entity.Product;
import com.example.villora.repository.OwnerRepository;
import com.example.villora.repository.ProductRepository;

import tools.jackson.databind.ObjectMapper;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/products")
@CrossOrigin(origins = "*")
public class ProductController {

    private final ProductRepository productRepository;
    private final OwnerRepository ownerRepository;
    private final ObjectMapper objectMapper;

    public ProductController(
            ProductRepository productRepository,
            OwnerRepository ownerRepository,
            ObjectMapper objectMapper) {

        this.productRepository = productRepository;
        this.ownerRepository = ownerRepository;
        this.objectMapper = objectMapper;
    }

    // ==========================================
    // ADD PRODUCT WITH IMAGE
    // ==========================================

    @PostMapping(value = "/add", consumes = "multipart/form-data")
    public ResponseEntity<?> addProduct(
            @RequestPart("product") String productJson,
            @RequestPart(value = "image", required = false)
            MultipartFile image) {

        try {
            Map<String, Object> data =
                    objectMapper.readValue(productJson, Map.class);

            if (data.get("ownerId") == null) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "Owner ID is required"));
            }

            Long ownerId = Long.valueOf(
                    data.get("ownerId").toString()
            );

            Owner owner = ownerRepository.findById(ownerId)
                    .orElse(null);

            if (owner == null) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "Owner not found"));
            }

            Product product = new Product();

            product.setProductName(
                    Objects.toString(data.get("productName"), "")
            );

            product.setCategory(
                    Objects.toString(data.get("category"), "")
            );

            product.setDescription(
                    Objects.toString(data.get("description"), "")
            );

            if (data.get("price") == null ||
                    data.get("stock") == null) {
                return ResponseEntity.badRequest()
                        .body(Map.of(
                                "message",
                                "Price and stock are required"
                        ));
            }

            BigDecimal price =
                    new BigDecimal(data.get("price").toString());

            if (price.compareTo(BigDecimal.ZERO) < 0) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "Price cannot be negative"));
            }

            int stock = Integer.parseInt(data.get("stock").toString());

            if (stock < 0) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "Stock cannot be negative"));
            }

            product.setPrice(price);
            product.setStock(stock);

            product.setUnit(
                    Objects.toString(data.get("unit"), "piece")
            );

            // Owner details from database
            product.setOwner(owner);
            product.setOwnerEmail(owner.getEmail());
            product.setShopName(owner.getShopName());

            // IMAGE UPLOAD
            if (image != null && !image.isEmpty()) {

                String contentType = image.getContentType();

                if (contentType == null ||
                        !contentType.startsWith("image/")) {

                    return ResponseEntity.badRequest()
                            .body(Map.of(
                                    "message",
                                    "Only image files are allowed"
                            ));
                }

                String originalName = Paths.get(
                        Objects.toString(
                                image.getOriginalFilename(),
                                "image"
                        )
                ).getFileName().toString();

                String extension = originalName.contains(".")
                        ? originalName.substring(
                                originalName.lastIndexOf(".")
                        )
                        : "";

                String fileName = UUID.randomUUID() + extension;

                Path uploadDir = Paths.get("uploads/products");

                Files.createDirectories(uploadDir);

                Path filePath = uploadDir.resolve(fileName);

                Files.copy(
                        image.getInputStream(),
                        filePath,
                        StandardCopyOption.REPLACE_EXISTING
                );

                product.setImageUrl(
                        "/uploads/products/" + fileName
                );
            }

            Product saved = productRepository.save(product);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "Product added successfully");
            response.put("id", saved.getId());
            response.put("productName", saved.getProductName());
            response.put("ownerEmail", saved.getOwnerEmail());
            response.put("shopName", saved.getShopName());
            response.put("imageUrl",
                    Objects.toString(saved.getImageUrl(), ""));

            return ResponseEntity.ok(response);

        } catch (Exception e) {

            e.printStackTrace();

            return ResponseEntity.badRequest().body(
                    Map.of(
                            "message",
                            Objects.toString(
                                    e.getMessage(),
                                    "Unable to add product"
                            )
                    )
            );
        }
    }

    // ==========================================
    // GET PRODUCTS BY OWNER ID
    // ==========================================

    @GetMapping("/owner/{ownerId}")
    public ResponseEntity<?> getOwnerProducts(
            @PathVariable Long ownerId) {

        if (!ownerRepository.existsById(ownerId)) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(
                productRepository.findByOwnerId(ownerId)
        );
    }

    // ==========================================
    // UPDATE PRODUCT
    // ==========================================

    @PutMapping("/{productId}/owner/{ownerId}")
    public ResponseEntity<?> updateProduct(
            @PathVariable Long productId,
            @PathVariable Long ownerId,
            @RequestBody Map<String, Object> data) {

        try {

            Product product = productRepository.findById(productId)
                    .orElse(null);

            if (product == null) {
                return ResponseEntity.notFound().build();
            }

            if (product.getOwner() == null ||
                    !product.getOwner().getId().equals(ownerId)) {

                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of(
                                "message",
                                "You cannot edit this product"
                        ));
            }

            if (data.containsKey("productName")) {
                product.setProductName(
                        Objects.toString(data.get("productName"), "")
                );
            }

            if (data.containsKey("category")) {
                product.setCategory(
                        Objects.toString(data.get("category"), "")
                );
            }

            if (data.containsKey("description")) {
                product.setDescription(
                        Objects.toString(data.get("description"), "")
                );
            }

            if (data.containsKey("price")) {

                BigDecimal price = new BigDecimal(
                        data.get("price").toString()
                );

                if (price.compareTo(BigDecimal.ZERO) < 0) {
                    return ResponseEntity.badRequest()
                            .body(Map.of(
                                    "message",
                                    "Price cannot be negative"
                            ));
                }

                product.setPrice(price);
            }

            if (data.containsKey("stock")) {

                int stock = Integer.parseInt(
                        data.get("stock").toString()
                );

                if (stock < 0) {
                    return ResponseEntity.badRequest()
                            .body(Map.of(
                                    "message",
                                    "Stock cannot be negative"
                            ));
                }

                product.setStock(stock);
            }

            if (data.containsKey("unit")) {
                product.setUnit(
                        Objects.toString(data.get("unit"), "piece")
                );
            }

            Product updated = productRepository.save(product);

            return ResponseEntity.ok(Map.of(
                    "message", "Product updated successfully",
                    "id", updated.getId()
            ));

        } catch (Exception e) {

            e.printStackTrace();

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            "Unable to update product"
                    ));
        }
    }

    // ==========================================
    // DELETE PRODUCT - ADMIN
    // DELETE /api/products/{productId}
    // ==========================================

    @DeleteMapping("/{productId}")
    public ResponseEntity<?> deleteProductByAdmin(
            @PathVariable Long productId) {

        try {

            Product product = productRepository.findById(productId)
                    .orElse(null);

            if (product == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of(
                                "message",
                                "Product not found"
                        ));
            }

            productRepository.delete(product);

            return ResponseEntity.ok(
                    Map.of("message", "Product deleted successfully")
            );

        } catch (Exception e) {

            e.printStackTrace();

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "message",
                            "Unable to delete product"
                    ));
        }
    }

    // ==========================================
    // DELETE PRODUCT - OWNER
    // DELETE /api/products/{productId}/owner/{ownerId}
    // ==========================================

    @DeleteMapping("/{productId}/owner/{ownerId}")
    public ResponseEntity<?> deleteProduct(
            @PathVariable Long productId,
            @PathVariable Long ownerId) {

        Product product = productRepository.findById(productId)
                .orElse(null);

        if (product == null) {
            return ResponseEntity.notFound().build();
        }

        if (product.getOwner() == null ||
                !product.getOwner().getId().equals(ownerId)) {

            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of(
                            "message",
                            "You cannot delete this product"
                    ));
        }

        productRepository.delete(product);

        return ResponseEntity.ok(
                Map.of("message", "Product deleted successfully")
        );
    }

    // ==========================================
    // GET ALL PRODUCTS WITH OWNER CONTACT DETAILS
    // GET /api/products/all
    // ==========================================

    @GetMapping("/all")
    public ResponseEntity<List<Map<String, Object>>> getAllProducts() {

        List<Product> products = productRepository.findAll();

        List<Map<String, Object>> response = products.stream()
                .map(product -> {

                    Map<String, Object> data = new HashMap<>();

                    data.put("id", product.getId());
                    data.put("productName", product.getProductName());
                    data.put("category", product.getCategory());
                    data.put("description", product.getDescription());
                    data.put("price", product.getPrice());
                    data.put("stock", product.getStock());
                    data.put("unit", product.getUnit());
                    data.put("imageUrl", product.getImageUrl());

                    data.put("ownerEmail", product.getOwnerEmail());
                    data.put("shopName", product.getShopName());

                    Owner owner = product.getOwner();

                    if (owner != null) {

                        data.put("ownerId", owner.getId());
                        data.put("ownerName", owner.getOwnerName());
                        data.put("ownerEmail", owner.getEmail());
                        data.put("shopName", owner.getShopName());

                    } else {

                        data.put("ownerId", null);
                        data.put("ownerName", null);
                    }

                    return data;

                })
                .collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }
}
