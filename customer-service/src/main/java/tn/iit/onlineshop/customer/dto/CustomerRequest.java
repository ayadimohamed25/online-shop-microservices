package tn.iit.onlineshop.customer.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CustomerRequest(
        @NotBlank(message = "firstName is required")
        @Size(max = 50, message = "firstName must be at most 50 characters")
        String firstName,

        @NotBlank(message = "lastName is required")
        @Size(max = 50, message = "lastName must be at most 50 characters")
        String lastName,

        @NotBlank(message = "email is required")
        @Email(message = "must be a well-formed email address")
        @Size(max = 120, message = "email must be at most 120 characters")
        String email,

        @Pattern(regexp = "\\d{8}", message = "must contain exactly 8 digits")
        String phone,

        @Size(max = 255, message = "address must be at most 255 characters")
        String address
) {
}
