package com.minipedidos.producer;

import com.minipedidos.model.Pedido;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Service
public class PedidoProducer {
    private static final Logger logger = LoggerFactory.getLogger(PedidoProducer.class);
    private static final String TOPICO = "pedidos-creados";
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public PedidoProducer(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public void enviarPedido(Pedido pedido) {
        String mensaje;
        try {
            mensaje = objectMapper.writeValueAsString(pedido);
        } catch (JacksonException e) {
            throw new IllegalArgumentException("No se pudo serializar el pedido", e);
        }
        kafkaTemplate.send(TOPICO, mensaje);
        logger.info("Pedido enviado a Kafka: {}", mensaje);
    }
}
