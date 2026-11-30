package com.minipedidos.consumer;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Segundo consumer group sobre el mismo topico. Cada grupo recibe todos los
 * mensajes de forma independiente (fan-out), mientras que los hilos de un
 * mismo grupo se reparten las particiones (balanceo).
 */
@Component
public class PedidoAuditoriaConsumer {
    private static final Logger logger = LoggerFactory.getLogger(PedidoAuditoriaConsumer.class);
    private static final String GRUPO = "minipedidos-auditoria";

    @KafkaListener(topics = "pedidos-creados", groupId = GRUPO)
    public void auditarPedido(ConsumerRecord<String, String> registro) {
        logger.info(
                "Auditoria [grupo={} hilo={}] -> particion={} offset={} key={} valor={}",
                GRUPO,
                Thread.currentThread().getName(),
                registro.partition(),
                registro.offset(),
                registro.key(),
                registro.value());
    }
}
