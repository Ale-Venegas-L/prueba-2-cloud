package com.minipedidos;

import com.minipedidos.model.EventoPedido;
import com.minipedidos.model.Pedido;
import com.minipedidos.model.PedidoEstado;
import com.minipedidos.repository.EventoPedidoRepository;
import com.minipedidos.repository.PedidoRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifica el CRUD publico de pedidos sin depender de un broker Kafka real.
 * El evento para Kafka queda en el outbox y el publicador esta deshabilitado
 * en el perfil de tests.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PedidoControllerTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private PedidoRepository pedidos;

    @Autowired
    private EventoPedidoRepository eventos;

    @BeforeEach
    void limpiarBaseDeDatos() {
        eventos.deleteAll();
        pedidos.deleteAll();
    }

    @Test
    void crudPublicoCompleto() throws Exception {
        mvc.perform(post("/api/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cliente":"Ana Torres","producto":"Monitor 27","cantidad":2}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pedidoId").isNumber())
                .andExpect(jsonPath("$.cliente").value("Ana Torres"))
                .andExpect(jsonPath("$.estado").value("PENDIENTE"));

        Pedido creado = pedidos.findAll().get(0);
        Long id = creado.getPedidoId();

        List<EventoPedido> pendientes = eventos.findAll();
        assertEquals(1, pendientes.size());
        EventoPedido evento = pendientes.get(0);
        assertEquals(id, evento.getPedidoId());
        assertNull(evento.getClave());
        assertNull(evento.getEnviadoEn());
        assertTrue(evento.getPayload().contains("Ana Torres"));

        mvc.perform(get("/api/pedidos/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.producto").value("Monitor 27"));

        mvc.perform(get("/api/pedidos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].pedidoId").value(id));

        mvc.perform(put("/api/pedidos/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cliente":"Ana Torres","producto":"Monitor 32","cantidad":4,"estado":"COMPLETADO"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.producto").value("Monitor 32"))
                .andExpect(jsonPath("$.cantidad").value(4))
                .andExpect(jsonPath("$.estado").value("COMPLETADO"));

        mvc.perform(delete("/api/pedidos/{id}", id))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/pedidos/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("El pedido " + id + " no existe."));
    }

    @Test
    void registraElClienteComoClaveCuandoSeSolicita() throws Exception {
        mvc.perform(post("/api/pedidos?conClave=true")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cliente":"Ana Torres","producto":"Teclado","cantidad":1}
                                """))
                .andExpect(status().isCreated());

        EventoPedido evento = eventos.findAll().get(0);
        assertEquals("Ana Torres", evento.getClave());
    }

    @Test
    void rechazaEstadoInvalidoYValidaciones() throws Exception {
        Pedido pedido = new Pedido();
        pedido.setCliente("Luis");
        pedido.setProducto("Teclado");
        pedido.setCantidad(1);
        pedido.setEstado(PedidoEstado.PENDIENTE);
        Pedido guardado = pedidos.save(pedido);

        mvc.perform(put("/api/pedidos/{id}", guardado.getPedidoId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cliente":"Luis","producto":"Teclado","cantidad":1,"estado":"VOLANDO"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(
                        "Estado no valido. Usa PENDIENTE, EN_PROCESO, COMPLETADO o CANCELADO."));

        mvc.perform(post("/api/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cliente":"","producto":"Teclado","cantidad":0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
    }

    @Test
    void rechazaCantidadFueraDeRango() throws Exception {
        mvc.perform(post("/api/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cliente":"Luis","producto":"Teclado","cantidad":10000}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("La cantidad no puede superar 9999"));
    }
}
