package com.minipedidos.producer;

import com.minipedidos.config.KafkaTopicConfig;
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

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public PedidoProducer(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    // Envio sin key: Kafka reparte los mensajes entre las particiones.
    public void enviarPedido(Pedido pedido) {
        enviarPedido(pedido, false);
    }

    // Envio con key: Kafka garantiza que la misma key caiga siempre en la
    // misma particion (el cliente se usa como key).
    public void enviarPedido(Pedido pedido, boolean conClave) {
        String mensaje = serializar(pedido);
        String clave = conClave ? claveDe(pedido) : null;

        logger.info("Enviando pedido -> conKey={} key={} mensaje={}",
                conClave, clave, mensaje);

        var futuro = (clave == null)
                ? kafkaTemplate.send(KafkaTopicConfig.TOPICO_PEDIDOS, mensaje)
                : kafkaTemplate.send(KafkaTopicConfig.TOPICO_PEDIDOS, clave, mensaje);

        futuro.whenComplete((resultado, error) -> {
            if (error != null) {
                logger.error("No se pudo enviar el pedido a Kafka", error);
                return;
            }
            var metadatos = resultado.getRecordMetadata();
            logger.info("Pedido publicado -> topico={} particion={} offset={} key={}",
                    metadatos.topic(), metadatos.partition(), metadatos.offset(), clave);
        });
    }

    private String claveDe(Pedido pedido) {
        if (pedido.getCliente() != null && !pedido.getCliente().isBlank()) {
            return pedido.getCliente();
        }
        return String.valueOf(pedido.getPedidoId());
    }

    private String serializar(Pedido pedido) {
        try {
            return objectMapper.writeValueAsString(pedido);
        } catch (JacksonException e) {
            throw new IllegalArgumentException("No se pudo serializar el pedido", e);
        }
    }
}
