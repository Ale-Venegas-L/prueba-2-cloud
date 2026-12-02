package com.minipedidos.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "pedidos")
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long pedidoId;

    @NotBlank(message = "El cliente es obligatorio")
    @Size(max = 120, message = "El cliente no puede superar los 120 caracteres")
    private String cliente;

    @NotBlank(message = "El producto es obligatorio")
    @Size(max = 120, message = "El producto no puede superar los 120 caracteres")
    private String producto;

    @Min(value = 1, message = "La cantidad debe ser mayor que cero")
    @Max(value = 9999, message = "La cantidad no puede superar 9999")
    private int cantidad;

    @Enumerated(jakarta.persistence.EnumType.STRING)
    private PedidoEstado estado;

    public Pedido() {
    }

    public Long getPedidoId() {
        return pedidoId;
    }

    public void setPedidoId(Long pedidoId) {
        this.pedidoId = pedidoId;
    }

    public String getCliente() {
        return cliente;
    }

    public void setCliente(String cliente) {
        this.cliente = cliente;
    }

    public String getProducto() {
        return producto;
    }

    public void setProducto(String producto) {
        this.producto = producto;
    }

    public int getCantidad() {
        return cantidad;
    }

    public void setCantidad(int cantidad) {
        this.cantidad = cantidad;
    }

    public PedidoEstado getEstado() {
        return estado;
    }

    public void setEstado(PedidoEstado estado) {
        this.estado = estado;
    }
}
