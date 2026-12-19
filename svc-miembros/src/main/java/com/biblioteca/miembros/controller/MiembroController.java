package com.biblioteca.miembros.controller;

import com.biblioteca.miembros.dto.MiembroRequest;
import com.biblioteca.miembros.model.Miembro;
import com.biblioteca.miembros.service.MiembroService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
public class MiembroController {

    private final MiembroService service;

    public MiembroController(MiembroService service) {
        this.service = service;
    }

    @GetMapping("/miembros/health")
    public Map<String, String> health() {
        return Map.of("servicio", "svc-miembros", "estado", "ok");
    }

    @PostMapping("/miembros")
    @ResponseStatus(HttpStatus.CREATED)
    public Miembro registrar(@Valid @RequestBody MiembroRequest dto) {
        return service.registrar(dto);
    }

    @GetMapping("/miembros/{id}")
    public Map<String, Object> consultar(@PathVariable("id") String id) throws Exception {
        return service.consultar(id);
    }
}
