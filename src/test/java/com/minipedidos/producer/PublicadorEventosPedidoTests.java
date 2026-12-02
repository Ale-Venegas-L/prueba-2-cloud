package com.minipedidos.producer;

import com.minipedidos.model.EventoPedido;
import com.minipedidos.repository.EventoPedidoRepository;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PublicadorEventosPedidoTests {

    private final EventoPedidoRepository eventos = mock(EventoPedidoRepository.class);
    private final PedidoProducer productor = mock(PedidoProducer.class);
    private final PublicadorEventosPedido publicador =
            new PublicadorEventosPedido(eventos, productor);

    @Test
    void publicaYMarcaElEventoComoEnviado() throws Exception {
        EventoPedido evento = new EventoPedido(1L, "{\"pedidoId\":1}", "Ana");
        when(eventos.findTop100ByEnviadoEnIsNullOrderByIdAsc())
                .thenReturn(List.of(evento));

        publicador.publicarPendientes();

        verify(productor).enviar("Ana", "{\"pedidoId\":1}");
        assertNotNull(evento.getEnviadoEn());
        verify(eventos).save(evento);
    }

    @Test
    void siKafkaFallaElEventoQuedaPendienteParaReintentar() throws Exception {
        EventoPedido evento = new EventoPedido(2L, "{}", null);
        when(eventos.findTop100ByEnviadoEnIsNullOrderByIdAsc())
                .thenReturn(List.of(evento));
        doThrow(new RuntimeException("broker caido"))
                .when(productor).enviar(null, "{}");

        publicador.publicarPendientes();

        assertNull(evento.getEnviadoEn());
        assertEquals(1, evento.getIntentos());
        assertEquals("broker caido", evento.getUltimoError());
        verify(eventos).save(evento);
    }
}
