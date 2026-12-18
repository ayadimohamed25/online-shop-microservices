package tn.iit.onlineshop.customer.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import tn.iit.onlineshop.customer.entity.Customer;
import tn.iit.onlineshop.customer.repository.CustomerRepository;

import java.util.List;

/** Sample customers loaded at startup. */
@Component
public class DataInitializer implements CommandLineRunner {

    private final CustomerRepository customerRepository;

    public DataInitializer(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Override
    public void run(String... args) {
        if (customerRepository.count() > 0) {
            return;
        }
        customerRepository.saveAll(List.of(
                new Customer("Amine", "Ben Salah", "amine.bensalah@gmail.com", "22345678", "12 Avenue Habib Bourguiba, Tunis"),
                new Customer("Yasmine", "Trabelsi", "yasmine.trabelsi@gmail.com", "55123456", "5 Rue de la Liberte, Sfax"),
                new Customer("Khalil", "Gharbi", "khalil.gharbi@gmail.com", "98765432", "20 Avenue de la Corniche, Sousse")
        ));
    }
}
