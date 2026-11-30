package com.minipedidos.streams;

import com.minipedidos.config.KafkaTopicConfig;

import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.errors.StreamsUncaughtExceptionHandler;
import org.apache.kafka.streams.kstream.Consumed;
import org.apache.kafka.streams.kstream.KStream;
import org.apache.kafka.streams.kstream.Produced;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafkaStreams;
import org.springframework.kafka.config.StreamsBuilderFactoryBeanConfigurer;

@Configuration
@EnableKafkaStreams
public class PedidoStreamsConfig {

    @Bean
    public KStream<String, String> pedidosStream(
            StreamsBuilder builder,
            ProcesadorPedidos procesador) {

        KStream<String, String> origen = builder.stream(
                KafkaTopicConfig.TOPICO_PEDIDOS,
                Consumed.with(Serdes.String(), Serdes.String())
                        .withName("pedidos-origen"));

        KStream<String, ProcesamientoPedido> procesados =
                origen.mapValues(procesador::procesar);

        // Pedidos con cantidad >= 3 -> alerta enriquecida.
        procesados
                .filter((clave, resultado) -> procesador.generaAlerta(resultado))
                .mapValues(procesador::aAlertaJson)
                .to(KafkaTopicConfig.TOPICO_ALERTAS,
                        Produced.with(Serdes.String(), Serdes.String())
                                .withName("alertas-destino"));

        // JSON invalido -> topico de errores (DLQ).
        procesados
                .filter((clave, resultado) -> !resultado.esValido())
                .mapValues(procesador::aErrorJson)
                .to(KafkaTopicConfig.TOPICO_ERRORES,
                        Produced.with(Serdes.String(), Serdes.String())
                                .withName("errores-destino"));

        return origen;
    }

    // Si una excepcion no controlada tumba un hilo, Streams lo reemplaza y
    // sigue procesando el resto de las particiones.
    @Bean
    public StreamsBuilderFactoryBeanConfigurer streamsUncaughtExceptionConfigurer() {
        return factoryBean -> factoryBean.setStreamsUncaughtExceptionHandler(
                excepcion -> StreamsUncaughtExceptionHandler
                        .StreamThreadExceptionResponse.REPLACE_THREAD);
    }
}
