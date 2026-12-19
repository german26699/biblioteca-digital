package com.biblioteca.miembros.repository;

import com.biblioteca.miembros.model.Miembro;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MiembroRepository extends JpaRepository<Miembro, String> {
}
