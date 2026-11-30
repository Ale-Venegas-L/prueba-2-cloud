package com.minipedidos.controller;

import com.minipedidos.model.Pedido;
import com.minipedidos.producer.PedidoProducer;
import com.minipedidos.repository.PedidoRepository;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/pedidos")
public class PedidoController {
    private final PedidoRepository pedidos;
    private final PedidoProducer pedidoProducer;

    public PedidoController(PedidoRepository pedidos, PedidoProducer pedidoProducer) {
        this.pedidos = pedidos;
        this.pedidoProducer = pedidoProducer;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Pedido crearPedido(
            @Valid @RequestBody Pedido pedido,
            @RequestParam(name = "conClave", defaultValue = "false") boolean conClave) {
        // El ID lo genera la base de datos; ignoramos cualquier valor enviado.
        pedido.setPedidoId(null);
        pedido.setEstado("PENDIENTE");
        Pedido guardado = pedidos.save(pedido);
        pedidoProducer.enviarPedido(guardado, conClave);
        return guardado;
    }

    @GetMapping
    public List<Pedido> listarPedidos() {
        return pedidos.findAllByOrderByPedidoIdAsc();
    }
}
