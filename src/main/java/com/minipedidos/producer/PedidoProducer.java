package com.minipedidos.producer;

import com.minipedidos.config.KafkaTopicConfig;
import com.minipedidos.model.Pedido;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.TimeUnit;

/**
 * Adaptador de salida hacia Kafka. La publicacion es sincrona para que el
 * outbox pueda saber si el mensaje llego al broker y reintentarlo si fallo.
 */
@Service
public class PedidoProducer {
    private static final Logger logger = LoggerFactory.getLogger(PedidoProducer.class);
    private static final Duration ESPERA_ENVIO = Duration.ofSeconds(5);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public PedidoProducer(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public String serializar(Pedido pedido) {
        try {
            return objectMapper.writeValueAsString(pedido);
        } catch (JacksonException e) {
            throw new IllegalArgumentException("No se pudo serializar el pedido", e);
        }
    }

    // Envio con key: Kafka garantiza que la misma key caiga siempre en la
    // misma particion (el cliente se usa como key).
    public String claveDe(Pedido pedido) {
        if (pedido.getCliente() != null && !pedido.getCliente().isBlank()) {
            return pedido.getCliente();
        }
        return String.valueOf(pedido.getPedidoId());
    }

    public void enviar(String clave, String payload) throws InterruptedException, ExecutionException, TimeoutException {
        var futuro = (clave == null)
                ? kafkaTemplate.send(KafkaTopicConfig.TOPICO_PEDIDOS, payload)
                : kafkaTemplate.send(KafkaTopicConfig.TOPICO_PEDIDOS, clave, payload);

        var metadatos = futuro.get(ESPERA_ENVIO.toSeconds(), TimeUnit.SECONDS).getRecordMetadata();
        logger.info("Pedido publicado -> topico={} particion={} offset={} key={}",
                metadatos.topic(), metadatos.partition(), metadatos.offset(), clave);
    }
}
