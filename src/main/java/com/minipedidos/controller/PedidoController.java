package com.minipedidos.controller;

import com.minipedidos.model.Pedido;
import com.minipedidos.repository.PedidoRepository;
import com.minipedidos.service.OutboxPedidos;
import com.minipedidos.producer.PedidoProducer;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

@RestController
@RequestMapping("/api/pedidos")
public class PedidoController {

    private final PedidoRepository pedidoRepository;
    private final PedidoProducer pedidoProducer;
    private final OutboxPedidos outboxPedidos;

    public PedidoController(PedidoRepository pedidoRepository,
                            PedidoProducer pedidoProducer,
                            OutboxPedidos outboxPedidos) {
        this.pedidoRepository = pedidoRepository;
        this.pedidoProducer = pedidoProducer;
        this.outboxPedidos = outboxPedidos;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Pedido crearPedido(@RequestBody Pedido pedido,
                              @RequestParam(value = "conClave", required = false, defaultValue = "false") boolean conClave) {

        // La base de datos genera el ID (IDENTITY)
        // El estado se establece por defecto en el modelo

        // Si se solicita, registrar el cliente como clave en el outbox
        if (conClave) {
            outboxPedidos.registrar(pedido, true);
        }

        // Publicar evento en el tópico pedidos-creados
        pedidoRepository.save(pedido);
        try {
            pedidoProducer.enviar(
                    String.valueOf(pedido.getPedidoId()),
                    "Pedido creado - ID: " + pedido.getPedidoId());
        } catch (InterruptedException | ExecutionException | TimeoutException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Error al publicar el evento en Kafka", e);
        }

        return pedido;
    }

    @GetMapping
    public List<Pedido> listarPedidos() {
        return pedidoRepository.findAll();
    }
}