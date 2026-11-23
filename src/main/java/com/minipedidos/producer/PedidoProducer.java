package com.minipedidos.producer;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.minipedidos.config.KafkaTopicConfig;
import com.minipedidos.model.Pedido;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class PedidoProducer {
    private static final Logger log = LoggerFactory.getLogger(PedidoProducer.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public PedidoProducer(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public void enviarPedido(Pedido pedido) {
        try {
            String mensaje = objectMapper.writeValueAsString(pedido);
            kafkaTemplate.send(KafkaTopicConfig.TOPICO_PEDIDOS, String.valueOf(pedido.getPedidoId()), mensaje);
            log.info("Pedido enviado a Kafka: {}", mensaje);
        } catch (JacksonException e) {
            throw new IllegalStateException("No fue posible serializar el pedido.", e);
        }
    }
}
