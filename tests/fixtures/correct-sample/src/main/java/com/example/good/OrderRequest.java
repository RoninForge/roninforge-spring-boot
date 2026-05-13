// Correct sample. DTO record with Jakarta validation.
package com.example.good;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record OrderRequest(
    @NotBlank @Size(max = 64) String sku,
    @Positive int quantity
) {}
