package com.minipedidos.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Evento pendiente de publicar en Kafka. Se guarda en la misma transaccion
 * que el pedido para no perder el mensaje si el broker no esta disponible.
 */
@Entity
@Table(name = "eventos_pedido")
public class EventoPedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long pedidoId;

    @Column(nullable = false, length = 2000)
    private String payload;

    @Column(length = 255)
    private String clave;

    @Column(nullable = false)
    private Instant creadoEn;

    private Instant enviadoEn;

    @Column(nullable = false)
    private int intentos;

    @Column(length = 500)
    private String ultimoError;

    protected EventoPedido() {
    }

    public EventoPedido(Long pedidoId, String payload, String clave) {
        this.pedidoId = pedidoId;
        this.payload = payload;
        this.clave = clave;
        this.creadoEn = Instant.now();
    }

    public void marcarEnviado() {
        this.enviadoEn = Instant.now();
        this.ultimoError = null;
    }

    public void registrarFallo(Throwable error) {
        this.intentos++;
        String mensaje = error.getMessage();
        if (mensaje == null || mensaje.isBlank()) {
            mensaje = error.getClass().getSimpleName();
        }
        // La columna DB tiene length=500, esta verificacion es defensa en profundidad
        this.ultimoError = mensaje;
    }

    public Long getId() {
        return id;
    }

    public Long getPedidoId() {
        return pedidoId;
    }

    public String getPayload() {
        return payload;
    }

    public String getClave() {
        return clave;
    }

    public Instant getCreadoEn() {
        return creadoEn;
    }

    public Instant getEnviadoEn() {
        return enviadoEn;
    }

    public int getIntentos() {
        return intentos;
    }

    public String getUltimoError() {
        return ultimoError;
    }
}
