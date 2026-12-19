package com.biblioteca.prestamos.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "prestamos")
public class Prestamo {
    @Id
    public String id;
    public String isbn;
    public String miembroId;
    public String fechaPrestamo;
    public String fechaDevolucionEstimada;
    public String fechaDevolucionReal;
    public String estado;
}
