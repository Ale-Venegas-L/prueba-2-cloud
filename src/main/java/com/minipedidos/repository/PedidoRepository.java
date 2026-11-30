package com.minipedidos.repository;

import com.minipedidos.model.Pedido;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    List<Pedido> findAllByOrderByPedidoIdAsc();
}
