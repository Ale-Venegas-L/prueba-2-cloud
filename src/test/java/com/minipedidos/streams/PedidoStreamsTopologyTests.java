package com.minipedidos.streams;

import com.minipedidos.config.KafkaTopicConfig;

import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.StreamsConfig;
import org.apache.kafka.streams.TestInputTopic;
import org.apache.kafka.streams.TestOutputTopic;
import org.apache.kafka.streams.TopologyTestDriver;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.json.JsonMapper;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PedidoStreamsTopologyTests {

    private TopologyTestDriver driver;
    private TestInputTopic<String, String> entrada;
    private TestOutputTopic<String, String> alertas;
    private TestOutputTopic<String, String> errores;

    @BeforeEach
    void setUp() {
        ProcesadorPedidos procesador = new ProcesadorPedidos(new JsonMapper());
        StreamsBuilder builder = new StreamsBuilder();
        new PedidoStreamsConfig().pedidosStream(builder, procesador);

        Properties propiedades = new Properties();
        propiedades.put(StreamsConfig.APPLICATION_ID_CONFIG, "minipedidos-test");
        propiedades.put(StreamsConfig.BOOTSTRAP_SERVERS_CONFIG, "dummy:9092");
        propiedades.put(StreamsConfig.DEFAULT_KEY_SERDE_CLASS_CONFIG, Serdes.StringSerde.class);
        propiedades.put(StreamsConfig.DEFAULT_VALUE_SERDE_CLASS_CONFIG, Serdes.StringSerde.class);

        driver = new TopologyTestDriver(builder.build(), propiedades);
        entrada = driver.createInputTopic(
                KafkaTopicConfig.TOPICO_PEDIDOS,
                new StringSerializer(), new StringSerializer());
        alertas = driver.createOutputTopic(
                KafkaTopicConfig.TOPICO_ALERTAS,
                new StringDeserializer(), new StringDeserializer());
        errores = driver.createOutputTopic(
                KafkaTopicConfig.TOPICO_ERRORES,
                new StringDeserializer(), new StringDeserializer());
    }

    @AfterEach
    void tearDown() {
        driver.close();
    }

    @Test
    void pedidoGrandeGeneraAlerta() {
        entrada.pipeInput("Ana",
                "{\"pedidoId\":1,\"cliente\":\"Ana\",\"producto\":\"Notebook\","
                        + "\"cantidad\":4,\"estado\":\"PENDIENTE\"}");

        assertFalse(alertas.isEmpty());
        assertTrue(errores.isEmpty());

        String alerta = alertas.readValue();
        assertTrue(alerta.contains("\"pedidoId\":1"));
        assertTrue(alerta.contains("\"severidad\":\"MEDIA\""));
        assertTrue(alerta.contains("\"generadaEn\""));
    }

    @Test
    void pedidoPequenoNoGeneraAlertaNiError() {
        entrada.pipeInput("Ana",
                "{\"pedidoId\":2,\"cliente\":\"Ana\",\"producto\":\"Mouse\","
                        + "\"cantidad\":1,\"estado\":\"PENDIENTE\"}");

        assertTrue(alertas.isEmpty());
        assertTrue(errores.isEmpty());
    }

    @Test
    void jsonInvalidoSeEnviaAlTopicoDeErrores() {
        entrada.pipeInput("Ana", "esto-no-es-json");

        assertTrue(alertas.isEmpty());
        assertFalse(errores.isEmpty());

        String error = errores.readValue();
        assertTrue(error.contains("\"mensajeOriginal\":\"esto-no-es-json\""));
    }
}
