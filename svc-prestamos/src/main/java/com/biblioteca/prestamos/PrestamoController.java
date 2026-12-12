
package com.biblioteca.prestamos;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.data.redis.core.StringRedisTemplate;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.time.Duration;

@RestController
public class PrestamoController {

    private final Map<String, Prestamo> prestamos =
            new ConcurrentHashMap<>();

    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;

    public PrestamoController(StringRedisTemplate redis,
                             ObjectMapper mapper) {
        this.redis = redis;
        this.mapper = mapper;
    }

    @GetMapping("/prestamos/health")
    public String health() {
        return "Prestamos funcionando correctamente";
    }

    @PostMapping("/prestamos")
    public ResponseEntity<?> registrar(
            @RequestBody Prestamo prestamo) {

        if (prestamo.id == null || prestamo.id.isBlank()) {
            return ResponseEntity.badRequest()
                    .body("El ID es obligatorio");
        }

        prestamo.estado = "ACTIVO";

        if (prestamos.putIfAbsent(prestamo.id, prestamo) != null) {
            return ResponseEntity.status(409)
                    .body("El prestamo ya existe");
        }

        redis.delete("prestamo:" + prestamo.id);

        return ResponseEntity.ok(prestamo);
    }

    @GetMapping("/prestamos/{id}")
    public ResponseEntity<?> consultar(
            @PathVariable("id") String id)
            throws Exception {

        long inicio = System.nanoTime();

        String clave = "prestamo:" + id;

        String cache = redis.opsForValue().get(clave);

        if (cache != null) {

            Prestamo prestamo =
                    mapper.readValue(cache, Prestamo.class);

            return ResponseEntity.ok(Map.of(
                    "fuente", "CACHE Redis",
                    "tiempoMs",
                    (System.nanoTime() - inicio) / 1000000.0,
                    "prestamo", prestamo
            ));
        }

        Prestamo prestamo = prestamos.get(id);

        if (prestamo == null) {
            return ResponseEntity.notFound().build();
        }

        Thread.sleep(80);

        redis.opsForValue().set(
                clave,
                mapper.writeValueAsString(prestamo),
                Duration.ofSeconds(60)
        );

        return ResponseEntity.ok(Map.of(
                "fuente", "BASE DE DATOS",
                "tiempoMs",
                (System.nanoTime() - inicio) / 1000000.0,
                "prestamo", prestamo
        ));
    }

    @PutMapping("/prestamos/{id}/devolver")
    public ResponseEntity<?> devolver(
            @PathVariable("id") String id) {

        Prestamo prestamo = prestamos.get(id);

        if (prestamo == null) {
            return ResponseEntity.notFound().build();
        }

        prestamo.estado = "DEVUELTO";

        redis.delete("prestamo:" + id);

        return ResponseEntity.ok(prestamo);
    }
}
