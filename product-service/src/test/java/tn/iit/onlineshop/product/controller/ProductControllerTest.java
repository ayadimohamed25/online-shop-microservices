package tn.iit.onlineshop.product.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.iit.onlineshop.product.dto.ProductRequest;
import tn.iit.onlineshop.product.dto.ProductResponse;
import tn.iit.onlineshop.product.exception.ConflictException;
import tn.iit.onlineshop.product.exception.ResourceNotFoundException;
import tn.iit.onlineshop.product.service.ProductService;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    @Test
    void create_validProduct_returns201WithLocation() throws Exception {
        when(productService.create(any(ProductRequest.class)))
                .thenReturn(new ProductResponse(6L, "Webcam", "HD", new BigDecimal("79.000"), 8));

        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Webcam\",\"description\":\"HD\",\"price\":79.000,\"stock\":8}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/products/6")))
                .andExpect(jsonPath("$.id").value(6))
                .andExpect(jsonPath("$.name").value("Webcam"));
    }

    @Test
    void create_negativePrice_returns400WithErrors() throws Exception {
        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Webcam\",\"price\":-5,\"stock\":8}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.path").value("/api/products"))
                .andExpect(jsonPath("$.errors.price").value("must be greater than 0"));
    }

    @Test
    void create_malformedJson_returns400() throws Exception {
        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content("{\"name\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed JSON request"));
    }

    @Test
    void getById_wrongType_returns400() throws Exception {
        mockMvc.perform(get("/api/products/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void getById_unknown_returns404() throws Exception {
        when(productService.findById(99L)).thenThrow(new ResourceNotFoundException("Product with id 99 not found"));

        mockMvc.perform(get("/api/products/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Product with id 99 not found"))
                .andExpect(jsonPath("$.path").value("/api/products/99"))
                .andExpect(jsonPath("$.errors").doesNotExist());
    }

    @Test
    void create_duplicateName_returns409() throws Exception {
        when(productService.create(any(ProductRequest.class)))
                .thenThrow(new ConflictException("Product with name 'Mouse' already exists"));

        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Mouse\",\"price\":10,\"stock\":1}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void decreaseStock_notEnough_returns409() throws Exception {
        when(productService.decreaseStock(eq(3L), eq(5)))
                .thenThrow(new ConflictException("Not enough stock for product 3: requested 5, available 2"));

        mockMvc.perform(post("/api/products/3/decrease-stock").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":5}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Not enough stock for product 3: requested 5, available 2"));
    }

    @Test
    void decreaseStock_zeroQuantity_returns400() throws Exception {
        mockMvc.perform(post("/api/products/3/decrease-stock").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.quantity").exists());
    }
}
