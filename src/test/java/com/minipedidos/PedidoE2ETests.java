package com.minipedidos;

import com.minipedidos.config.KafkaTopicConfig;
import com.minipedidos.model.Pedido;

import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.streams.KafkaStreams;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.config.StreamsBuilderFactoryBean;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Pruebas E2E reales: levantan un broker Kafka con Testcontainers, arrancan la
 * aplicacion completa y verifican el recorrido
 * API REST -> pedidos-creados -> Kafka Streams -> pedidos-alertas/errores.
 *
 * Se omiten automaticamente si Docker no esta disponible.
 */
@Tag("e2e")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@Testcontainers(disabledWithoutDocker = true)
@ActiveProfiles("e2e")
class PedidoE2ETests {

    private static final Duration ESPERA = Duration.ofSeconds(45);

    @Container
    @ServiceConnection
    static final KafkaContainer KAFKA =
            new KafkaContainer(DockerImageName.parse("apache/kafka:4.1.2"));

    @Autowired
    private TestRestTemplate rest;

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private StreamsBuilderFactoryBean streamsFactory;

    @Value("${spring.kafka.consumer.group-id}")
    private String grupoConsumidores;

    @BeforeEach
    void esperarStreamsEnEjecucion() {
        esperarHasta(Duration.ofSeconds(60), this::streamsEnEjecucion,
                "que Kafka Streams quede en estado RUNNING");
    }

    @Test
    void pedidoGrandeGeneraAlertaEnriquecida() {
        Pedido creado = crearPedido("E2E-Alerta", "Notebook", 5, true);

        ConsumerRecord<String, String> alerta = esperarRegistro(
                KafkaTopicConfig.TOPICO_ALERTAS,
                registro -> contienePedido(registro.value(), creado.getPedidoId()),
                ESPERA);

        assertTrue(alerta.value().contains("\"severidad\":\"ALTA\""),
                "La cantidad 5 debe generar severidad ALTA");
        assertTrue(alerta.value().contains("\"cliente\":\"E2E-Alerta\""),
                "La alerta debe conservar los datos del pedido");
        assertTrue(alerta.value().contains("\"generadaEn\""),
                "La alerta debe incluir el timestamp de generacion");
    }

    @Test
    void pedidoPequenoSeFiltraYNoGeneraAlerta() {
        Pedido chico = crearPedido("E2E-Filtro", "Mouse", 1, true);

        // La misma key garantiza la misma particion: si el pedido chico
        // generara una alerta, apareceria antes que la alerta marcadora.
        esperarRegistro(KafkaTopicConfig.TOPICO_PEDIDOS,
                registro -> contienePedido(registro.value(), chico.getPedidoId()),
                ESPERA);

        Pedido grande = crearPedido("E2E-Filtro", "Monitor", 5, true);

        List<ConsumerRecord<String, String>> alertas = leer(
                KafkaTopicConfig.TOPICO_ALERTAS,
                registro -> contienePedido(registro.value(), grande.getPedidoId()),
                ESPERA);

        assertTrue(alertas.stream()
                        .anyMatch(registro -> contienePedido(registro.value(), grande.getPedidoId())),
                "La alerta marcadora del pedido grande no llego");
        assertTrue(alertas.stream()
                        .noneMatch(registro -> contienePedido(registro.value(), chico.getPedidoId())),
                "Un pedido con cantidad menor a 3 no debe generar alerta");
    }

    @Test
    void jsonInvalidoSeDerivaAlTopicoDeErrores() throws Exception {
        String marca = "json-invalido-" + UUID.randomUUID();

        kafkaTemplate.send(KafkaTopicConfig.TOPICO_PEDIDOS, "esto-no-es-json-" + marca)
                .get(10, TimeUnit.SECONDS);

        ConsumerRecord<String, String> error = esperarRegistro(
                KafkaTopicConfig.TOPICO_ERRORES,
                registro -> registro.value().contains(marca),
                ESPERA);

        assertTrue(error.value().contains("\"mensajeOriginal\""),
                "El DLQ debe conservar el mensaje original");
        assertTrue(error.value().contains("\"error\""),
                "El DLQ debe indicar la causa del fallo");
    }

    @Test
    void laClaveEsElClienteSoloCuandoSeSolicita() {
        String cliente = "E2E-Key-" + UUID.randomUUID();
        Pedido conClave = crearPedido(cliente, "Teclado", 1, true);
        Pedido sinClave = crearPedido(cliente, "Teclado", 1, false);

        ConsumerRecord<String, String> conKey = esperarRegistro(
                KafkaTopicConfig.TOPICO_PEDIDOS,
                registro -> contienePedido(registro.value(), conClave.getPedidoId()),
                ESPERA);
        ConsumerRecord<String, String> sinKey = esperarRegistro(
                KafkaTopicConfig.TOPICO_PEDIDOS,
                registro -> contienePedido(registro.value(), sinClave.getPedidoId()),
                ESPERA);

        assertEquals(cliente, conKey.key(),
                "Con ?conClave=true la key debe ser el cliente");
        assertNull(sinKey.key(),
                "Sin ?conClave la key debe ser nula");
    }

    @Test
    void elConsumerGroupRegistraOffsets() {
        crearPedido("E2E-Grupo", "Monitor", 4, false);

        esperarHasta(ESPERA, () -> offsetsCommitidos(grupoConsumidores),
                "que el consumer group " + grupoConsumidores + " confirme offsets");

        assertTrue(offsetsCommitidos(grupoConsumidores),
                "El consumer group debe haber procesado y confirmado mensajes");
    }

    private Pedido crearPedido(String cliente, String producto, int cantidad, boolean conClave) {
        Pedido pedido = new Pedido();
        pedido.setCliente(cliente);
        pedido.setProducto(producto);
        pedido.setCantidad(cantidad);

        String url = conClave ? "/api/pedidos?conClave=true" : "/api/pedidos";
        ResponseEntity<Pedido> respuesta = rest.postForEntity(url, pedido, Pedido.class);

        assertEquals(HttpStatus.CREATED, respuesta.getStatusCode());
        assertNotNull(respuesta.getBody());
        assertNotNull(respuesta.getBody().getPedidoId(),
                "La base de datos debe generar el identificador");
        return respuesta.getBody();
    }

    private ConsumerRecord<String, String> esperarRegistro(
            String topico,
            Predicate<ConsumerRecord<String, String>> filtro,
            Duration timeout) {
        return leer(topico, filtro, timeout).stream()
                .filter(filtro)
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "No llego ningun mensaje a " + topico + " dentro de " + timeout));
    }

    /**
     * Lee un topico desde el inicio y acumula mensajes hasta encontrar el que
     * cumple el filtro de corte (o hasta agotar el tiempo).
     */
    private List<ConsumerRecord<String, String>> leer(
            String topico,
            Predicate<ConsumerRecord<String, String>> corte,
            Duration timeout) {

        List<ConsumerRecord<String, String>> encontrados = new ArrayList<>();

        try (KafkaConsumer<String, String> consumidor = new KafkaConsumer<>(propiedadesConsumidor())) {
            consumidor.subscribe(List.of(topico));
            long limite = System.nanoTime() + timeout.toNanos();

            while (System.nanoTime() < limite) {
                for (ConsumerRecord<String, String> registro
                        : consumidor.poll(Duration.ofMillis(500))) {
                    encontrados.add(registro);
                    if (corte.test(registro)) {
                        return encontrados;
                    }
                }
            }
            return encontrados;
        }
    }

    private Map<String, Object> propiedadesConsumidor() {
        return Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "e2e-lectura-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
    }

    private boolean contienePedido(String json, Long pedidoId) {
        return json != null && json.contains("\"pedidoId\":" + pedidoId);
    }

    private boolean streamsEnEjecucion() {
        try {
            KafkaStreams streams = streamsFactory.getKafkaStreams();
            return streams != null && streams.state() == KafkaStreams.State.RUNNING;
        } catch (IllegalStateException e) {
            return false;
        }
    }

    private boolean offsetsCommitidos(String grupo) {
        try (AdminClient admin = AdminClient.create(Map.of(
                AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers()))) {
            long total = admin.listConsumerGroupOffsets(grupo)
                    .partitionsToOffsetAndMetadata()
                    .get(10, TimeUnit.SECONDS)
                    .values().stream()
                    .mapToLong(offset -> offset == null ? 0 : offset.offset())
                    .sum();
            return total > 0;
        } catch (Exception e) {
            return false;
        }
    }

    private void esperarHasta(Duration timeout, BooleanSupplier condicion, String descripcion) {
        long limite = System.nanoTime() + timeout.toNanos();
        while (System.nanoTime() < limite) {
            if (condicion.getAsBoolean()) {
                return;
            }
            try {
                Thread.sleep(200);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                fail("Espera interrumpida: " + descripcion);
            }
        }
        fail("Tiempo de espera agotado esperando " + descripcion);
    }
}
