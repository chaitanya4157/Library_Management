package com.chaitanya.library.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record MemberRequest(
        @NotBlank(message = "Name is required") String name,
        @NotBlank(message = "Email is required") @Email(message = "Email format is invalid") String email,
        @Pattern(regexp = "^$|^[0-9]{10}$", message = "Phone must be 10 digits") String phone
) {
}
