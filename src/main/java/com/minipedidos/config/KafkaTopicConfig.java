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
    private final int retentionDays;

    public KafkaTopicConfig(
            @Value("${app.kafka.topic.replicas:3}") int replicas,
            @Value("${app.kafka.topic.min-insync-replicas:2}") int minInsyncReplicas,
            @Value("${app.kafka.topic.retention-days:7}") int retentionDays) {
        this.replicas = replicas;
        this.minInsyncReplicas = minInsyncReplicas;
        this.retentionDays = retentionDays;
    }

    // Topico principal: pedidos creados por la API REST.
    @Bean
    public NewTopic pedidosCreados() {
        long retentionMs = java.time.Duration.ofDays(retentionDays).toMillis();
        return TopicBuilder.name(TOPICO_PEDIDOS)
                .partitions(3)
                .replicas(replicas)
                .config("retention.ms", Long.toString(retentionMs))
                .config("cleanup.policy", "delete")
                .config("min.insync.replicas", Integer.toString(minInsyncReplicas))
                .build();
    }

    // Segundo topico: destino de alertas generadas a partir de los pedidos.
    @Bean
    public NewTopic pedidosAlertas() {
        long retentionMs = java.time.Duration.ofDays(retentionDays - 4).toMillis(); // 3 dias
        return TopicBuilder.name(TOPICO_ALERTAS)
                .partitions(3)
                .replicas(replicas)
                .config("retention.ms", Long.toString(retentionMs))
                .config("cleanup.policy", "delete")
                .config("min.insync.replicas", Integer.toString(minInsyncReplicas))
                .build();
    }

    // Tercer topico: eventos que no pudieron procesarse (DLQ).
    @Bean
    public NewTopic pedidosErrores() {
        long retentionMs = java.time.Duration.ofDays(retentionDays).toMillis(); // 7 dias
        return TopicBuilder.name(TOPICO_ERRORES)
                .partitions(3)
                .replicas(replicas)
                .config("retention.ms", Long.toString(retentionMs))
                .config("cleanup.policy", "delete")
                .config("min.insync.replicas", Integer.toString(minInsyncReplicas))
                .build();
    }
}
