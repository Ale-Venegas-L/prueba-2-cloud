package com.minipedidos.streams;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProcesadorPedidosTests {

    private ProcesadorPedidos procesador;

    @BeforeEach
    void setUp() {
        procesador = new ProcesadorPedidos(new JsonMapper());
    }

    @Test
    void pedidoValidoGeneraAlertaEnriquecida() {
        ProcesamientoPedido resultado = procesador.procesar(
                "{\"pedidoId\":10,\"cliente\":\"Ana\",\"producto\":\"Notebook\","
                        + "\"cantidad\":4,\"estado\":\"PENDIENTE\"}");

        assertTrue(resultado.esValido());
        assertTrue(procesador.generaAlerta(resultado));

        String alerta = procesador.aAlertaJson(resultado);
        assertTrue(alerta.contains("\"severidad\":\"MEDIA\""));
        assertTrue(alerta.contains("\"generadaEn\""));
        assertTrue(alerta.contains("\"cliente\":\"Ana\""));
        assertTrue(alerta.contains("\"pedidoId\":10"));
    }

    @Test
    void cantidadCincoGeneraSeveridadAlta() {
        ProcesamientoPedido resultado = procesador.procesar(
                "{\"pedidoId\":11,\"cliente\":\"Luis\",\"producto\":\"Mouse\","
                        + "\"cantidad\":5,\"estado\":\"PENDIENTE\"}");

        assertTrue(procesador.generaAlerta(resultado));
        assertTrue(procesador.aAlertaJson(resultado).contains("\"severidad\":\"ALTA\""));
    }

    @Test
    void pedidoPequenoNoGeneraAlerta() {
        ProcesamientoPedido resultado = procesador.procesar(
                "{\"pedidoId\":12,\"cliente\":\"Marta\",\"producto\":\"Teclado\","
                        + "\"cantidad\":2,\"estado\":\"PENDIENTE\"}");

        assertTrue(resultado.esValido());
        assertFalse(procesador.generaAlerta(resultado));
    }

    @Test
    void jsonInvalidoSeEnviaAErrores() {
        ProcesamientoPedido resultado = procesador.procesar("esto-no-es-json");

        assertFalse(resultado.esValido());
        assertNotNull(resultado.error());

        String error = procesador.aErrorJson(resultado);
        assertTrue(error.contains("\"mensajeOriginal\":\"esto-no-es-json\""));
        assertTrue(error.contains("\"error\""));
    }

    @Test
    void mensajeVacioEsInvalido() {
        ProcesamientoPedido resultado = procesador.procesar("   ");

        assertFalse(resultado.esValido());
        assertFalse(procesador.generaAlerta(resultado));
    }
}
