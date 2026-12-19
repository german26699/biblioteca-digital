package com.biblioteca.miembros.service;

import com.biblioteca.miembros.dto.MiembroRequest;
import com.biblioteca.miembros.model.Miembro;
import com.biblioteca.miembros.repository.MiembroRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.Map;
import java.time.LocalDate;
import java.util.UUID;

@Service
public class MiembroService {

    private final MiembroRepository repository;
    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;
    private final long demoraMs;

    public MiembroService(MiembroRepository repository, StringRedisTemplate redis,
                          ObjectMapper mapper, @Value("${biblioteca.demo.demora-ms:80}") long demoraMs) {
        this.repository = repository;
        this.redis = redis;
        this.mapper = mapper;
        this.demoraMs = demoraMs;
    }

    public synchronized Miembro registrar(MiembroRequest dto) {
        Miembro miembro = new Miembro();
        miembro.id = "M-" + UUID.randomUUID();
        miembro.nombre = dto.nombre();
        miembro.email = dto.email();
        miembro.tipoMiembro = dto.tipoMiembro();
        miembro.fechaRegistro = LocalDate.now().toString();
        miembro.prestamosActivos = 0;
        Miembro guardado = repository.save(miembro);
        redis.delete("miembro:" + guardado.id);
        return guardado;
    }

    public synchronized Map<String, Object> consultar(String id) throws Exception {
        long inicio = System.nanoTime();
        String clave = "miembro:" + id;

        // 1. Consultar primero Redis.
        String cache = redis.opsForValue().get(clave);
        if (cache != null) {
            Miembro dato = mapper.readValue(cache, Miembro.class);
            return respuesta("CACHE Redis", inicio, dato);
        }

        // 2. Si no está en Redis, consultar PostgreSQL.
        Miembro dato = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro no encontrado"));

        // Demora configurable de prueba en las consultas a PostgreSQL.
        Thread.sleep(demoraMs);

        // 3. Guardar el resultado en Redis con TTL de 120 segundos.
        redis.opsForValue().set(clave, mapper.writeValueAsString(dato),
                Duration.ofSeconds(120));

        return respuesta("BASE DE DATOS", inicio, dato);
    }

    private Map<String, Object> respuesta(String fuente, long inicio, Miembro dato) {
        return Map.of(
                "fuente", fuente,
                "tiempoMs", (System.nanoTime() - inicio) / 1_000_000.0,
                "miembro", dato
        );
    }
}
