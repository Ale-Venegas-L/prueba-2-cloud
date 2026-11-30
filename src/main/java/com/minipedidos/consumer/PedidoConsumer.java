package com.minipedidos.consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class PedidoConsumer {
    private static final Logger logger = LoggerFactory.getLogger(PedidoConsumer.class);

    @KafkaListener(topics = "pedidos-creados", groupId = "minipedidos-consumidores", concurrency = "2")
    public void recibirPedido(String mensaje) {
        logger.info("Pedido recibido desde Kafka: {}", mensaje);
        logger.info("Hilo consumidor: {}",
                Thread.currentThread().getName());
    }
}
