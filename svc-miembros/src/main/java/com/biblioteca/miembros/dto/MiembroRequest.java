package com.biblioteca.miembros.dto;

import jakarta.validation.constraints.*;

public record MiembroRequest(
        @NotBlank String nombre,
        @NotBlank @Email String email,
        @NotBlank @Pattern(regexp = "ESTUDIANTE|DOCENTE|EXTERNO") String tipoMiembro
) {}
