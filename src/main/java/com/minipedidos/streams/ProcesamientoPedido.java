package com.minipedidos.streams;

import com.minipedidos.model.Pedido;

/**
 * Resultado de interpretar un evento de Kafka. Si el JSON es invalido, el
 * pedido queda en null y se conserva el mensaje original para enviarlo a la
 * cola de errores.
 */
public record ProcesamientoPedido(String mensajeOriginal, Pedido pedido, String error) {

    public static ProcesamientoPedido valido(String mensajeOriginal, Pedido pedido) {
        return new ProcesamientoPedido(mensajeOriginal, pedido, null);
    }

    public static ProcesamientoPedido invalido(String mensajeOriginal, String error) {
        return new ProcesamientoPedido(mensajeOriginal, null, error);
    }

    public boolean esValido() {
        return pedido != null;
    }
}
