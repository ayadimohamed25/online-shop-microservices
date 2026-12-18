package tn.iit.onlineshop.product.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import tn.iit.onlineshop.product.entity.Product;
import tn.iit.onlineshop.product.repository.ProductRepository;

import java.math.BigDecimal;
import java.util.List;

/** Sample data loaded at startup (prices in TND). USB-C Hub has stock 0 for the 409 demo. */
@Component
public class DataInitializer implements CommandLineRunner {

    private final ProductRepository productRepository;

    public DataInitializer(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public void run(String... args) {
        if (productRepository.count() > 0) {
            return;
        }
        productRepository.saveAll(List.of(
                new Product("Laptop", "15.6\" laptop, 16 GB RAM, 512 GB SSD", new BigDecimal("2499.000"), 10),
                new Product("Mouse", "Wireless optical mouse", new BigDecimal("35.500"), 20),
                new Product("Keyboard", "Mechanical keyboard, AZERTY layout", new BigDecimal("89.900"), 15),
                new Product("Monitor", "27\" IPS monitor, 1440p", new BigDecimal("650.000"), 5),
                new Product("USB-C Hub", "7-in-1 USB-C hub", new BigDecimal("120.000"), 0)
        ));
    }
}
