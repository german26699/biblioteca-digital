package com.biblioteca.prestamos.dto;

import jakarta.validation.constraints.*;

public record PrestamoRequest(
        @NotBlank String isbn,
        @NotBlank String miembroId,
        String fechaDevolucionEstimada
) {}
