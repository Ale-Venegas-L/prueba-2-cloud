package com.minipedidos.consumer;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class PedidoConsumer {
    private static final Logger logger = LoggerFactory.getLogger(PedidoConsumer.class);
    private static final String GRUPO = "minipedidos-consumidores";

    @KafkaListener(topics = "pedidos-creados", groupId = GRUPO, concurrency = "2")
    public void recibirPedido(ConsumerRecord<String, String> registro) {
        logger.info(
                "Pedido recibido [grupo={} hilo={}] -> particion={} offset={} key={} valor={}",
                GRUPO,
                Thread.currentThread().getName(),
                registro.partition(),
                registro.offset(),
                registro.key(),
                registro.value());
    }
}
