package com.biblioteca.catalogo.controller;

import com.biblioteca.catalogo.dto.LibroRequest;
import com.biblioteca.catalogo.model.Libro;
import com.biblioteca.catalogo.service.LibroService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
public class LibroController {

    private final LibroService service;

    public LibroController(LibroService service) {
        this.service = service;
    }

    @GetMapping("/catalogo/health")
    public Map<String, String> health() {
        return Map.of("servicio", "svc-catalogo", "estado", "ok");
    }

    @PostMapping("/libros")
    @ResponseStatus(HttpStatus.CREATED)
    public Libro registrar(@Valid @RequestBody LibroRequest dto) {
        return service.registrar(dto);
    }

    @GetMapping("/libros/{isbn}")
    public Map<String, Object> consultar(@PathVariable("isbn") String isbn) throws Exception {
        return service.consultar(isbn);
    }
}
