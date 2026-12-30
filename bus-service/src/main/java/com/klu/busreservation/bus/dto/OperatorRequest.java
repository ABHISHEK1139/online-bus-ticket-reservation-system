package com.klu.busreservation.bus.dto;

import com.klu.busreservation.bus.entity.Operator;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record OperatorRequest(
        @NotBlank(message = "name is required")
        @Size(max = 100, message = "name must be at most 100 characters")
        String name,

        @Email(message = "contactEmail must be a valid email")
        @Size(max = 150, message = "contactEmail must be at most 150 characters")
        String contactEmail,

        @Pattern(regexp = "^[0-9+\\- ]{10,15}$", message = "phone must be 10-15 digits")
        String phone
) {
    public Operator toEntity() {
        return new Operator(name, contactEmail, phone);
    }
}
