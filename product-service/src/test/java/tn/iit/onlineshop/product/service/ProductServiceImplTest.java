package tn.iit.onlineshop.product.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.iit.onlineshop.product.dto.ProductRequest;
import tn.iit.onlineshop.product.dto.ProductResponse;
import tn.iit.onlineshop.product.entity.Product;
import tn.iit.onlineshop.product.exception.ConflictException;
import tn.iit.onlineshop.product.exception.ResourceNotFoundException;
import tn.iit.onlineshop.product.repository.ProductRepository;
import tn.iit.onlineshop.product.service.impl.ProductServiceImpl;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductServiceImpl productService;

    private Product product(Long id, String name, int stock) {
        Product p = new Product(name, "desc", new BigDecimal("35.500"), stock);
        p.setId(id);
        return p;
    }

    @Test
    void findById_unknownId_throwsNotFound() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Product with id 99 not found");
    }

    @Test
    void create_duplicateName_throwsConflict() {
        when(productRepository.existsByNameIgnoreCase("Mouse")).thenReturn(true);
        ProductRequest request = new ProductRequest("Mouse", null, new BigDecimal("10"), 5);

        assertThatThrownBy(() -> productService.create(request))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already exists");
        verify(productRepository, never()).save(any());
    }

    @Test
    void create_newName_savesProduct() {
        when(productRepository.existsByNameIgnoreCase("Webcam")).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setId(6L);
            return p;
        });

        ProductResponse response = productService.create(new ProductRequest(" Webcam ", "HD", new BigDecimal("79.000"), 8));

        assertThat(response.id()).isEqualTo(6L);
        assertThat(response.name()).isEqualTo("Webcam");
    }

    @Test
    void update_nameUsedByAnotherProduct_throwsConflict() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product(1L, "Laptop", 10)));
        when(productRepository.existsByNameIgnoreCaseAndIdNot("Mouse", 1L)).thenReturn(true);

        assertThatThrownBy(() -> productService.update(1L, new ProductRequest("Mouse", null, BigDecimal.ONE, 1)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void decreaseStock_enoughStock_decreases() {
        when(productRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(product(2L, "Mouse", 20)));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductResponse response = productService.decreaseStock(2L, 3);

        assertThat(response.stock()).isEqualTo(17);
    }

    @Test
    void decreaseStock_notEnoughStock_throwsConflict() {
        when(productRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(product(3L, "Keyboard", 2)));

        assertThatThrownBy(() -> productService.decreaseStock(3L, 5))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Not enough stock for product 3: requested 5, available 2");
        verify(productRepository, never()).save(any());
    }

    @Test
    void decreaseStock_unknownProduct_throwsNotFound() {
        when(productRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.decreaseStock(99L, 1))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
