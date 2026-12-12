
package com.biblioteca.catalogo;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.data.redis.core.StringRedisTemplate;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.time.Duration;

@RestController
public class LibroController {

    private final Map<String, Libro> libros =
            new ConcurrentHashMap<>();

    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;

    public LibroController(StringRedisTemplate redis,
                           ObjectMapper mapper) {
        this.redis = redis;
        this.mapper = mapper;
    }

    @GetMapping("/catalogo/health")
    public String health() {
        return "Catalogo funcionando correctamente";
    }

    @PostMapping("/libros")
    public ResponseEntity<?> registrar(@RequestBody Libro libro) {

        if (libro.isbn == null || libro.isbn.isBlank()) {
            return ResponseEntity.badRequest()
                    .body("El ISBN es obligatorio");
        }

        libros.put(libro.isbn, libro);
        redis.delete("libro:" + libro.isbn);

        return ResponseEntity.ok(libro);
    }

    @GetMapping("/libros/{isbn}")
    public ResponseEntity<?> consultar(
            @PathVariable("isbn") String isbn)
            throws Exception {

        long inicio = System.nanoTime();

        String clave = "libro:" + isbn;

        String cache = redis.opsForValue().get(clave);

        if (cache != null) {

            Libro libro = mapper.readValue(cache, Libro.class);

            return ResponseEntity.ok(Map.of(
                    "fuente", "CACHE Redis",
                    "tiempoMs", (System.nanoTime() - inicio) / 1000000.0,
                    "libro", libro
            ));
        }

        Libro libro = libros.get(isbn);

        if (libro == null) {
            return ResponseEntity.notFound().build();
        }

        // Simulamos la demora de una base de datos
        Thread.sleep(80);

        redis.opsForValue().set(
                clave,
                mapper.writeValueAsString(libro),
                Duration.ofSeconds(60)
        );

        return ResponseEntity.ok(Map.of(
                "fuente", "BASE DE DATOS",
                "tiempoMs", (System.nanoTime() - inicio) / 1000000.0,
                "libro", libro
        ));
    }
}
