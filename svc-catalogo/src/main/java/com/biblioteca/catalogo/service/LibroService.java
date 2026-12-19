package com.biblioteca.catalogo.service;

import com.biblioteca.catalogo.dto.LibroRequest;
import com.biblioteca.catalogo.model.Libro;
import com.biblioteca.catalogo.repository.LibroRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.Map;

@Service
public class LibroService {

    private final LibroRepository repository;
    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;
    private final long demoraMs;

    public LibroService(LibroRepository repository, StringRedisTemplate redis,
                          ObjectMapper mapper, @Value("${biblioteca.demo.demora-ms:80}") long demoraMs) {
        this.repository = repository;
        this.redis = redis;
        this.mapper = mapper;
        this.demoraMs = demoraMs;
    }

    public synchronized Libro registrar(LibroRequest dto) {
        if (dto.copiasDisponibles() > dto.copiasTotales()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Las copias disponibles no pueden superar las totales");
        }
        if (repository.existsById(dto.isbn())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El ISBN ya existe");
        }
        Libro libro = new Libro();
        libro.isbn = dto.isbn();
        libro.titulo = dto.titulo();
        libro.autor = dto.autor();
        libro.genero = dto.genero();
        libro.anioPublicacion = dto.anioPublicacion();
        libro.copiasTotales = dto.copiasTotales();
        libro.copiasDisponibles = dto.copiasDisponibles();
        libro.disponible = libro.copiasDisponibles > 0;
        Libro guardado = repository.save(libro);
        redis.delete("libro:" + guardado.isbn);
        return guardado;
    }

    public synchronized Map<String, Object> consultar(String id) throws Exception {
        long inicio = System.nanoTime();
        String clave = "libro:" + id;

        // 1. Consultar primero Redis.
        String cache = redis.opsForValue().get(clave);
        if (cache != null) {
            Libro dato = mapper.readValue(cache, Libro.class);
            return respuesta("CACHE Redis", inicio, dato);
        }

        // 2. Si no está en Redis, consultar PostgreSQL.
        Libro dato = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro no encontrado"));

        // Demora configurable de prueba en las consultas a PostgreSQL.
        Thread.sleep(demoraMs);

        // 3. Guardar el resultado en Redis con TTL de 60 segundos.
        redis.opsForValue().set(clave, mapper.writeValueAsString(dato),
                Duration.ofSeconds(60));

        return respuesta("BASE DE DATOS", inicio, dato);
    }

    private Map<String, Object> respuesta(String fuente, long inicio, Libro dato) {
        return Map.of(
                "fuente", fuente,
                "tiempoMs", (System.nanoTime() - inicio) / 1_000_000.0,
                "libro", dato
        );
    }
}
