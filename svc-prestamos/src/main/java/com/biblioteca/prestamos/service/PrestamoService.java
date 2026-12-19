package com.biblioteca.prestamos.service;

import com.biblioteca.prestamos.dto.PrestamoRequest;
import com.biblioteca.prestamos.model.Prestamo;
import com.biblioteca.prestamos.repository.PrestamoRepository;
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
import java.time.format.DateTimeParseException;

@Service
public class PrestamoService {

    private final PrestamoRepository repository;
    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;
    private final long demoraMs;

    public PrestamoService(PrestamoRepository repository, StringRedisTemplate redis,
                          ObjectMapper mapper, @Value("${biblioteca.demo.demora-ms:80}") long demoraMs) {
        this.repository = repository;
        this.redis = redis;
        this.mapper = mapper;
        this.demoraMs = demoraMs;
    }

    public synchronized Prestamo registrar(PrestamoRequest dto) {
        LocalDate hoy = LocalDate.now();
        LocalDate limite = hoy.plusDays(14);
        if (dto.fechaDevolucionEstimada() != null && !dto.fechaDevolucionEstimada().isBlank()) {
            try {
                limite = LocalDate.parse(dto.fechaDevolucionEstimada());
            } catch (DateTimeParseException ex) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Fecha inválida: use AAAA-MM-DD");
            }
            if (limite.isBefore(hoy)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La devolución no puede ser anterior al préstamo");
            }
        }
        Prestamo prestamo = new Prestamo();
        prestamo.id = "PRE-" + UUID.randomUUID();
        prestamo.isbn = dto.isbn();
        prestamo.miembroId = dto.miembroId();
        prestamo.fechaPrestamo = hoy.toString();
        prestamo.fechaDevolucionEstimada = limite.toString();
        prestamo.fechaDevolucionReal = null;
        prestamo.estado = "ACTIVO";
        Prestamo guardado = repository.save(prestamo);
        redis.delete("prestamo:" + guardado.id);
        return guardado;
    }

    public synchronized Map<String, Object> consultar(String id) throws Exception {
        long inicio = System.nanoTime();
        String clave = "prestamo:" + id;

        // 1. Consultar primero Redis.
        String cache = redis.opsForValue().get(clave);
        if (cache != null) {
            Prestamo dato = mapper.readValue(cache, Prestamo.class);
            return respuesta("CACHE Redis", inicio, dato);
        }

        // 2. Si no está en Redis, consultar PostgreSQL.
        Prestamo dato = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro no encontrado"));
        // Al consultar la base, actualizamos los préstamos vencidos aún no devueltos.
        if ("ACTIVO".equals(dato.estado)
                && LocalDate.parse(dato.fechaDevolucionEstimada).isBefore(LocalDate.now())) {
            dato.estado = "ATRASADO";
            dato = repository.save(dato);
        }

        // Demora configurable de prueba en las consultas a PostgreSQL.
        Thread.sleep(demoraMs);

        // 3. Guardar el resultado en Redis con TTL de 60 segundos.
        redis.opsForValue().set(clave, mapper.writeValueAsString(dato),
                Duration.ofSeconds(60));

        return respuesta("BASE DE DATOS", inicio, dato);
    }

    private Map<String, Object> respuesta(String fuente, long inicio, Prestamo dato) {
        return Map.of(
                "fuente", fuente,
                "tiempoMs", (System.nanoTime() - inicio) / 1_000_000.0,
                "prestamo", dato
        );
    }

    public synchronized Prestamo devolver(String id) {
        Prestamo prestamo = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Préstamo no encontrado"));
        if (!"DEVUELTO".equals(prestamo.estado)) {
            prestamo.estado = "DEVUELTO";
            prestamo.fechaDevolucionReal = LocalDate.now().toString();
            prestamo = repository.save(prestamo);
        }
        // La próxima consulta recupera el estado actualizado desde PostgreSQL.
        redis.delete("prestamo:" + id);
        return prestamo;
    }
}
