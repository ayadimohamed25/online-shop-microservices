package tn.iit.onlineshop.product.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.onlineshop.product.dto.ProductRequest;
import tn.iit.onlineshop.product.dto.ProductResponse;
import tn.iit.onlineshop.product.entity.Product;
import tn.iit.onlineshop.product.exception.ConflictException;
import tn.iit.onlineshop.product.exception.ResourceNotFoundException;
import tn.iit.onlineshop.product.mapper.ProductMapper;
import tn.iit.onlineshop.product.repository.ProductRepository;
import tn.iit.onlineshop.product.service.ProductService;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;

    public ProductServiceImpl(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public List<ProductResponse> findAll() {
        return productRepository.findAll().stream().map(ProductMapper::toResponse).toList();
    }

    @Override
    public ProductResponse findById(Long id) {
        return ProductMapper.toResponse(getProduct(id));
    }

    @Override
    @Transactional
    public ProductResponse create(ProductRequest request) {
        String name = request.name().trim();
        if (productRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Product with name '" + name + "' already exists");
        }
        Product saved = productRepository.save(ProductMapper.toEntity(request));
        return ProductMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = getProduct(id);
        String name = request.name().trim();
        if (productRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("Product with name '" + name + "' already exists");
        }
        ProductMapper.updateEntity(product, request);
        return ProductMapper.toResponse(productRepository.save(product));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Product product = getProduct(id);
        productRepository.delete(product);
    }

    @Override
    @Transactional
    public ProductResponse decreaseStock(Long id, int quantity) {
        Product product = productRepository.findByIdForUpdate(id)
                .orElseThrow(() -> notFound(id));
        if (product.getStock() < quantity) {
            throw new ConflictException("Not enough stock for product " + id + ": requested " + quantity
                    + ", available " + product.getStock());
        }
        product.setStock(product.getStock() - quantity);
        return ProductMapper.toResponse(productRepository.save(product));
    }

    private Product getProduct(Long id) {
        return productRepository.findById(id).orElseThrow(() -> notFound(id));
    }

    private ResourceNotFoundException notFound(Long id) {
        return new ResourceNotFoundException("Product with id " + id + " not found");
    }
}
