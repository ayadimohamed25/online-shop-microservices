package tn.iit.onlineshop.customer.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.iit.onlineshop.customer.dto.CustomerRequest;
import tn.iit.onlineshop.customer.dto.CustomerResponse;
import tn.iit.onlineshop.customer.exception.ConflictException;
import tn.iit.onlineshop.customer.exception.ResourceNotFoundException;
import tn.iit.onlineshop.customer.service.CustomerService;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CustomerController.class)
class CustomerControllerTest {

    private static final String VALID_BODY = """
            {"firstName":"Sami","lastName":"Jlassi","email":"sami.jlassi@gmail.com","phone":"20111222","address":"Bizerte"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CustomerService customerService;

    @Test
    void create_validCustomer_returns201WithLocation() throws Exception {
        when(customerService.create(any(CustomerRequest.class))).thenReturn(
                new CustomerResponse(4L, "Sami", "Jlassi", "sami.jlassi@gmail.com", "20111222", "Bizerte"));

        mockMvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/customers/4")))
                .andExpect(jsonPath("$.id").value(4))
                .andExpect(jsonPath("$.email").value("sami.jlassi@gmail.com"));
    }

    @Test
    void create_invalidEmail_returns400() throws Exception {
        mockMvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Sami\",\"lastName\":\"Jlassi\",\"email\":\"not-an-email\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.errors.email").value("must be a well-formed email address"));
    }

    @Test
    void create_badPhone_returns400() throws Exception {
        mockMvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Sami\",\"lastName\":\"Jlassi\",\"email\":\"s@j.tn\",\"phone\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.phone").value("must contain exactly 8 digits"));
    }

    @Test
    void getById_unknown_returns404() throws Exception {
        when(customerService.findById(99L)).thenThrow(new ResourceNotFoundException("Customer with id 99 not found"));

        mockMvc.perform(get("/api/customers/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Customer with id 99 not found"))
                .andExpect(jsonPath("$.path").value("/api/customers/99"));
    }

    @Test
    void create_duplicateEmail_returns409() throws Exception {
        when(customerService.create(any(CustomerRequest.class)))
                .thenThrow(new ConflictException("Customer with email 'sami.jlassi@gmail.com' already exists"));

        mockMvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"));
    }
}
