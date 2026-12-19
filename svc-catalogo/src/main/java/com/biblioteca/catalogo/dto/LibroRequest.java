package com.biblioteca.catalogo.dto;

import jakarta.validation.constraints.*;

public record LibroRequest(
        @NotBlank String isbn,
        @NotBlank String titulo,
        @NotBlank String autor,
        @NotBlank String genero,
        @NotNull @Positive Integer anioPublicacion,
        Boolean disponible,
        @NotNull @Min(0) Integer copiasTotales,
        @NotNull @Min(0) Integer copiasDisponibles
) {}
