package tn.iit.onlineshop.product.mapper;

import tn.iit.onlineshop.product.dto.ProductRequest;
import tn.iit.onlineshop.product.dto.ProductResponse;
import tn.iit.onlineshop.product.entity.Product;

/** Converts between the JPA entity and the DTOs (the entity never leaves the service). */
public final class ProductMapper {

    private ProductMapper() {
    }

    public static Product toEntity(ProductRequest request) {
        return new Product(request.name().trim(), request.description(), request.price(), request.stock());
    }

    public static void updateEntity(Product product, ProductRequest request) {
        product.setName(request.name().trim());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setStock(request.stock());
    }

    public static ProductResponse toResponse(Product product) {
        return new ProductResponse(product.getId(), product.getName(), product.getDescription(),
                product.getPrice(), product.getStock());
    }
}
