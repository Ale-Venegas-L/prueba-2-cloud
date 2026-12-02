package com.minipedidos.service;

import com.minipedidos.model.EventoPedido;
import com.minipedidos.model.Pedido;
import com.minipedidos.producer.PedidoProducer;
import com.minipedidos.repository.EventoPedidoRepository;

import org.springframework.stereotype.Service;

/**
 * Registra en la base de datos el evento que debe publicarse en Kafka.
 * El envio real lo hace {@link com.minipedidos.producer.PublicadorEventosPedido}.
 */
@Service
public class OutboxPedidos {

    private final EventoPedidoRepository eventos;
    private final PedidoProducer productor;

    public OutboxPedidos(EventoPedidoRepository eventos, PedidoProducer productor) {
        this.eventos = eventos;
        this.productor = productor;
    }

    public void registrar(Pedido pedido, boolean conClave) {
        String payload = productor.serializar(pedido);
        String clave = conClave ? productor.claveDe(pedido) : null;
        eventos.save(new EventoPedido(pedido.getPedidoId(), payload, clave));
    }
}
