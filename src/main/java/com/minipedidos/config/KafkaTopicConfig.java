package com.minipedidos.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    public static final String TOPICO_PEDIDOS = "pedidos-creados";
    public static final String TOPICO_ALERTAS = "pedidos-alertas";
    public static final String TOPICO_ERRORES = "pedidos-errores";

    private final int replicas;
    private final int minInsyncReplicas;

    public KafkaTopicConfig(
            @Value("${app.kafka.topic.replicas:3}") int replicas,
            @Value("${app.kafka.topic.min-insync-replicas:2}") int minInsyncReplicas) {
        this.replicas = replicas;
        this.minInsyncReplicas = minInsyncReplicas;
    }

    // Topico principal: pedidos creados por la API REST.
    @Bean
    public NewTopic pedidosCreados() {
        return TopicBuilder.name(TOPICO_PEDIDOS)
                .partitions(3)
                .replicas(replicas)
                .config("retention.ms", "604800000") // 7 dias
                .config("cleanup.policy", "delete")
                .config("min.insync.replicas", Integer.toString(minInsyncReplicas))
                .build();
    }

    // Segundo topico: destino de alertas generadas a partir de los pedidos.
    @Bean
    public NewTopic pedidosAlertas() {
        return TopicBuilder.name(TOPICO_ALERTAS)
                .partitions(3)
                .replicas(replicas)
                .config("retention.ms", "259200000") // 3 dias
                .config("cleanup.policy", "delete")
                .config("min.insync.replicas", Integer.toString(minInsyncReplicas))
                .build();
    }

    // Tercer topico: eventos que no pudieron procesarse (DLQ).
    @Bean
    public NewTopic pedidosErrores() {
        return TopicBuilder.name(TOPICO_ERRORES)
                .partitions(3)
                .replicas(replicas)
                .config("retention.ms", "604800000") // 7 dias
                .config("cleanup.policy", "delete")
                .config("min.insync.replicas", Integer.toString(minInsyncReplicas))
                .build();
    }
}
