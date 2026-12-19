package com.biblioteca.catalogo.repository;

import com.biblioteca.catalogo.model.Libro;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LibroRepository extends JpaRepository<Libro, String> {
}
