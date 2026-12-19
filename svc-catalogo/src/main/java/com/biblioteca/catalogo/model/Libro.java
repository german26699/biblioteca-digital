package com.biblioteca.catalogo.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "libros")
public class Libro {
    @Id
    public String isbn;
    public String titulo;
    public String autor;
    public String genero;
    public Integer anioPublicacion;
    public Boolean disponible;
    public Integer copiasTotales;
    public Integer copiasDisponibles;
}
