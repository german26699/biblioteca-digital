package com.biblioteca.miembros.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "miembros")
public class Miembro {
    @Id
    public String id;
    public String nombre;
    public String email;
    public String tipoMiembro;
    public String fechaRegistro;
    public Integer prestamosActivos;
}
