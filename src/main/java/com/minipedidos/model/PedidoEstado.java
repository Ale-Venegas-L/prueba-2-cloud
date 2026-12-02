package com.minipedidos.model;

/**
 * Estado posible de un pedido.
 * Define valores permitidos y evita cadenas arbitrarias.
 */
public enum PedidoEstado {

    PENDIENTE("Pendiente"),
    EN_PROCESO("En proceso"),
    COMPLETADO("Completado"),
    CANCELADO("Cancelado");

    private final String descripcion;

    PedidoEstado(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDescripcion() {
        return descripcion;
    }

    @Override
    public String toString() {
        return name();
    }
    
    // Helper para convertir de String a enum (usado al cargar desde DB)
    public static PedidoEstado fromString(String texto) {
        for (PedidoEstado pe : values()) {
            if (pe.descripcion.equalsIgnoreCase(texto) || pe.name().equalsIgnoreCase(texto)) {
                return pe;
            }
        }
        return PENDIENTE; // valor por defecto
    }
}