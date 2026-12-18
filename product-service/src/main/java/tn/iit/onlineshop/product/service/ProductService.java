package tn.iit.onlineshop.product.service;

import tn.iit.onlineshop.product.dto.ProductRequest;
import tn.iit.onlineshop.product.dto.ProductResponse;

import java.util.List;

public interface ProductService {

    List<ProductResponse> findAll();

    ProductResponse findById(Long id);

    ProductResponse create(ProductRequest request);

    ProductResponse update(Long id, ProductRequest request);

    void delete(Long id);

    ProductResponse decreaseStock(Long id, int quantity);
}
