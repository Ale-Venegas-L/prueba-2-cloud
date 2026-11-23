package com.minipedidos.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    public static final String TOPICO_PEDIDOS = "pedidos-creados";

    @Bean
    public NewTopic pedidosCreados() {
        return TopicBuilder.name(TOPICO_PEDIDOS)
                .partitions(3)
                .replicas(1)
                .config("retention.ms", "604800000")
                .config("cleanup.policy", "delete")
                .config("min.insync.replicas", "1")
                .build();
    }
}
