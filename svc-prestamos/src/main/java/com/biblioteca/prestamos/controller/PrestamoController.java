package com.biblioteca.prestamos.controller;

import com.biblioteca.prestamos.dto.PrestamoRequest;
import com.biblioteca.prestamos.model.Prestamo;
import com.biblioteca.prestamos.service.PrestamoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
public class PrestamoController {

    private final PrestamoService service;

    public PrestamoController(PrestamoService service) {
        this.service = service;
    }

    @GetMapping("/prestamos/health")
    public Map<String, String> health() {
        return Map.of("servicio", "svc-prestamos", "estado", "ok");
    }

    @PostMapping("/prestamos")
    @ResponseStatus(HttpStatus.CREATED)
    public Prestamo registrar(@Valid @RequestBody PrestamoRequest dto) {
        return service.registrar(dto);
    }

    @GetMapping("/prestamos/{id}")
    public Map<String, Object> consultar(@PathVariable("id") String id) throws Exception {
        return service.consultar(id);
    }

    @PutMapping("/prestamos/{id}/devolver")
    public Prestamo devolver(@PathVariable("id") String id) {
        return service.devolver(id);
    }
}
