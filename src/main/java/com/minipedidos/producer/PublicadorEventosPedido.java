package com.minipedidos.producer;

import com.minipedidos.model.EventoPedido;
import com.minipedidos.repository.EventoPedidoRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Publica periodicamente los eventos pendientes del outbox. Si Kafka falla,
 * el evento queda en la base de datos y se reintenta en la siguiente pasada.
 */
@Component
@ConditionalOnProperty(name = "app.outbox.habilitado", havingValue = "true", matchIfMissing = true)
public class PublicadorEventosPedido {

    private static final Logger logger = LoggerFactory.getLogger(PublicadorEventosPedido.class);

    private final EventoPedidoRepository eventos;
    private final PedidoProducer productor;

    public PublicadorEventosPedido(EventoPedidoRepository eventos, PedidoProducer productor) {
        this.eventos = eventos;
        this.productor = productor;
    }

    @Scheduled(fixedDelayString = "${app.outbox.intervalo-ms:3000}")
    public void publicarPendientes() {
        List<EventoPedido> pendientes = eventos.findTop100ByEnviadoEnIsNullOrderByIdAsc();

        for (EventoPedido evento : pendientes) {
            try {
                productor.enviar(evento.getClave(), evento.getPayload());
                evento.marcarEnviado();
                eventos.save(evento);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                registrarFallo(evento, e);
                return;
            } catch (Exception e) {
                registrarFallo(evento, e);
                // Si el broker no responde, no se insiste con el resto del lote:
                // se reintenta en la proxima ejecucion programada.
                return;
            }
        }
    }

    private void registrarFallo(EventoPedido evento, Exception error) {
        evento.registrarFallo(error);
        eventos.save(evento);
        logger.warn("No se pudo publicar el evento {} del pedido {} (intento {}): {}",
                evento.getId(), evento.getPedidoId(), evento.getIntentos(), error.getMessage());
    }
}
