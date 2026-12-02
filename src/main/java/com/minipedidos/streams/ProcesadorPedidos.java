package com.minipedidos.streams;

import com.minipedidos.model.Pedido;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Logica pura de procesamiento de eventos: parseo de JSON, filtro de pedidos
 * que generan alerta y enriquecimiento de la alerta.
 */
@Component
public class ProcesadorPedidos {
    private static final Logger logger = LoggerFactory.getLogger(ProcesadorPedidos.class);
    private static final int CANTIDAD_MINIMA_ALERTA = 3;
    private static final int CANTIDAD_SEVERIDAD_ALTA = 5;

    private final ObjectMapper objectMapper;

    public ProcesadorPedidos(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public ProcesamientoPedido procesar(String mensaje) {
        if (mensaje == null || mensaje.isBlank()) {
            return ProcesamientoPedido.invalido(mensaje, "El evento esta vacio.");
        }
        try {
            Pedido pedido = objectMapper.readValue(mensaje, Pedido.class);
            return ProcesamientoPedido.valido(mensaje, pedido);
        } catch (JacksonException e) {
            logger.warn("Evento JSON invalido, se enviara a errores: {}", mensaje);
            return ProcesamientoPedido.invalido(mensaje, "JSON invalido: " + e.getMessage());
        }
    }

    // Filtro: solo los pedidos grandes generan alerta.
    public boolean generaAlerta(ProcesamientoPedido resultado) {
        return resultado.esValido()
                && resultado.pedido().getCantidad() >= CANTIDAD_MINIMA_ALERTA;
    }

    public String aAlertaJson(ProcesamientoPedido resultado) {
        Pedido pedido = resultado.pedido();

        Map<String, Object> alerta = new LinkedHashMap<>();
        alerta.put("pedidoId", pedido.getPedidoId());
        alerta.put("cliente", pedido.getCliente());
        alerta.put("producto", pedido.getProducto());
        alerta.put("cantidad", pedido.getCantidad());
        alerta.put("estadoPedido", pedido.getEstado().toString());
        alerta.put("severidad", pedido.getCantidad() >= CANTIDAD_SEVERIDAD_ALTA ? "ALTA" : "MEDIA");
        alerta.put("mensaje", String.format(
                "Pedido %d de %s requiere revision: %d unidades de %s",
                pedido.getPedidoId(),
                pedido.getCliente(),
                pedido.getCantidad(),
                pedido.getProducto()));
        alerta.put("generadaEn", Instant.now().toString());

        return serializar(alerta);
    }

    public String aErrorJson(ProcesamientoPedido resultado) {
        Map<String, Object> error = new LinkedHashMap<>();
        error.put("error", resultado.error());
        error.put("mensajeOriginal", resultado.mensajeOriginal());
        error.put("generadaEn", Instant.now().toString());

        return serializar(error);
    }

    private String serializar(Map<String, Object> valor) {
        try {
            return objectMapper.writeValueAsString(valor);
        } catch (JacksonException e) {
            throw new IllegalStateException("No se pudo serializar el evento procesado", e);
        }
    }
}
