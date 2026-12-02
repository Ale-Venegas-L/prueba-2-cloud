/*
 * MiniPedidos - interfaz publica de pedidos.
 * Consume /api/pedidos (CRUD publico) y mantiene la vista sincronizada.
 */
"use strict";

document.addEventListener("DOMContentLoaded", () => {
    const API = "/api/pedidos";

    // Formulario de creacion
    const formulario = document.getElementById("form-pedido");
    const cliente = document.getElementById("cliente");
    const producto = document.getElementById("producto");
    const cantidad = document.getElementById("cantidad");
    const conClave = document.getElementById("con-clave");
    const botonCrear = document.getElementById("btn-crear");
    const errorFormulario = document.getElementById("form-error");

    // Listado
    const cuerpo = document.getElementById("cuerpo-pedidos");
    const buscar = document.getElementById("buscar");
    const botonActualizar = document.getElementById("btn-actualizar");
    const estadoCarga = document.getElementById("estado-carga");
    const estadoVacio = document.getElementById("estado-vacio");
    const tablaWrap = document.getElementById("tabla-wrap");
    const resumenLista = document.getElementById("resumen-lista");

    // Resumen
    const statTotal = document.getElementById("stat-total");
    const statPendientes = document.getElementById("stat-pendientes");
    const statUnidades = document.getElementById("stat-unidades");
    const statClientes = document.getElementById("stat-clientes");

    // Dialogo de edicion
    const dialogoEdicion = document.getElementById("dialogo-edicion");
    const formularioEdicion = document.getElementById("form-edicion");
    const edicionId = document.getElementById("edicion-id");
    const edicionReferencia = document.getElementById("edicion-referencia");
    const edicionCliente = document.getElementById("edicion-cliente");
    const edicionProducto = document.getElementById("edicion-producto");
    const edicionCantidad = document.getElementById("edicion-cantidad");
    const edicionEstado = document.getElementById("edicion-estado");
    const errorEdicion = document.getElementById("edicion-error");
    const botonGuardar = document.getElementById("btn-guardar");

    // Dialogo de eliminacion
    const dialogoEliminar = document.getElementById("dialogo-eliminar");
    const formularioEliminar = document.getElementById("form-eliminar");
    const eliminarReferencia = document.getElementById("eliminar-referencia");
    const eliminarCliente = document.getElementById("eliminar-cliente");
    const botonEliminar = document.getElementById("btn-eliminar");

    const toasts = document.getElementById("toasts");

    const ETIQUETAS_ESTADO = {
        PENDIENTE: "Pendiente",
        EN_PROCESO: "En proceso",
        COMPLETADO: "Completado",
        CANCELADO: "Cancelado"
    };

    let pedidos = [];
    let pedidoParaEliminar = null;
    let cargando = false;

    // ============================================================
    // Utilidades
    // ============================================================
    function normalizar(texto) {
        return String(texto ?? "")
            .normalize("NFD")
            .replace(/[\u0300-\u036f]/g, "")
            .toLowerCase()
            .trim();
    }

    function etiquetaEstado(estado) {
        return ETIQUETAS_ESTADO[estado] || estado || "Sin estado";
    }

    function claseEstado(estado) {
        switch (estado) {
            case "PENDIENTE":
                return "badge--pendiente";
            case "EN_PROCESO":
                return "badge--proceso";
            case "COMPLETADO":
                return "badge--completado";
            case "CANCELADO":
                return "badge--cancelado";
            default:
                return "badge--pendiente";
        }
    }

    function mostrarError(elemento, mensaje) {
        elemento.textContent = mensaje;
        elemento.hidden = false;
    }

    function ocultarError(elemento) {
        elemento.textContent = "";
        elemento.hidden = true;
    }

    function mostrarToast(mensaje, tipo = "info") {
        const toast = document.createElement("div");
        toast.className = `toast toast--${tipo}`;
        toast.textContent = mensaje;
        toasts.appendChild(toast);
        window.setTimeout(() => toast.remove(), 4200);
    }

    function cambiarBoton(boton, cargando, textoCargando, textoNormal) {
        boton.disabled = cargando;
        boton.textContent = cargando ? textoCargando : textoNormal;
    }

    async function solicitar(url, opciones = {}) {
        const { headers, ...resto } = opciones;
        const respuesta = await fetch(url, {
            credentials: "same-origin",
            cache: "no-store",
            ...resto,
            headers: {
                Accept: "application/json",
                ...(headers || {})
            }
        });

        if (respuesta.status === 204) {
            return null;
        }

        const texto = await respuesta.text();
        let datos = null;
        if (texto) {
            try {
                datos = JSON.parse(texto);
            } catch {
                datos = null;
            }
        }

        if (!respuesta.ok) {
            const mensaje = datos?.error
                || datos?.detail
                || datos?.message
                || (respuesta.status === 404
                    ? "El pedido no existe."
                    : `No fue posible completar la operación (HTTP ${respuesta.status}).`);
            throw new Error(mensaje);
        }

        return datos;
    }

    // ============================================================
    // Render
    // ============================================================
    function actualizarEstadisticas() {
        const total = pedidos.length;
        const pendientes = pedidos.filter((pedido) => pedido.estado === "PENDIENTE").length;
        const unidades = pedidos.reduce(
            (acumulado, pedido) => acumulado + (Number(pedido.cantidad) || 0),
            0
        );
        const clientes = new Set(
            pedidos.map((pedido) => normalizar(pedido.cliente)).filter(Boolean)
        ).size;

        statTotal.textContent = String(total);
        statPendientes.textContent = String(pendientes);
        statUnidades.textContent = String(unidades);
        statClientes.textContent = String(clientes);
    }

    function crearCelda(texto, etiqueta, clase) {
        const celda = document.createElement("td");
        if (etiqueta) {
            celda.dataset.label = etiqueta;
        }
        if (clase) {
            celda.className = clase;
        }
        celda.textContent = texto;
        return celda;
    }

    function crearBotonAccion(texto, accion, id, peligro = false) {
        const boton = document.createElement("button");
        boton.type = "button";
        boton.className = `btn btn--sm ${peligro ? "btn--danger" : "btn--ghost"}`;
        boton.dataset.accion = accion;
        boton.dataset.id = String(id);
        boton.textContent = texto;
        return boton;
    }

    function crearFila(pedido) {
        const fila = document.createElement("tr");

        fila.appendChild(crearCelda(`#${pedido.pedidoId}`, "ID", "cell-id"));
        fila.appendChild(crearCelda(pedido.cliente, "Cliente", "cell-strong"));
        fila.appendChild(crearCelda(pedido.producto, "Producto"));
        fila.appendChild(crearCelda(String(pedido.cantidad), "Cantidad", "cell-cantidad"));

        const celdaEstado = document.createElement("td");
        celdaEstado.dataset.label = "Estado";
        const badge = document.createElement("span");
        badge.className = `badge ${claseEstado(pedido.estado)}`;
        badge.textContent = etiquetaEstado(pedido.estado);
        celdaEstado.appendChild(badge);
        fila.appendChild(celdaEstado);

        const celdaAcciones = document.createElement("td");
        celdaAcciones.dataset.label = "Acciones";
        const acciones = document.createElement("div");
        acciones.className = "acciones";
        acciones.appendChild(crearBotonAccion("Editar", "editar", pedido.pedidoId));
        acciones.appendChild(crearBotonAccion("Eliminar", "eliminar", pedido.pedidoId, true));
        celdaAcciones.appendChild(acciones);
        fila.appendChild(celdaAcciones);

        return fila;
    }

    function pedidosFiltrados() {
        const termino = normalizar(buscar.value);
        const ordenados = [...pedidos].sort(
            (a, b) => Number(b.pedidoId) - Number(a.pedidoId)
        );

        if (!termino) {
            return ordenados;
        }

        return ordenados.filter((pedido) => {
            const contenido = [
                pedido.pedidoId,
                pedido.cliente,
                pedido.producto,
                pedido.estado,
                etiquetaEstado(pedido.estado)
            ].map(normalizar).join(" ");
            return contenido.includes(termino);
        });
    }

    function render() {
        actualizarEstadisticas();

        if (cargando) {
            estadoCarga.hidden = false;
            estadoVacio.hidden = true;
            tablaWrap.hidden = true;
            resumenLista.textContent = "Cargando pedidos...";
            return;
        }

        estadoCarga.hidden = true;

        const visibles = pedidosFiltrados();
        cuerpo.replaceChildren();
        visibles.forEach((pedido) => cuerpo.appendChild(crearFila(pedido)));

        const hayPedidos = pedidos.length > 0;
        const hayResultados = visibles.length > 0;

        tablaWrap.hidden = !hayResultados;
        estadoVacio.hidden = hayResultados;

        if (!hayPedidos) {
            estadoVacio.querySelector("h3").textContent = "Todavía no hay pedidos";
            estadoVacio.querySelector("p").textContent =
                "Usa el formulario para registrar el primer pedido.";
            resumenLista.textContent = "Sin pedidos registrados";
        } else if (!hayResultados) {
            estadoVacio.querySelector("h3").textContent = "Sin coincidencias";
            estadoVacio.querySelector("p").textContent =
                "Prueba con otro cliente, producto o número de pedido.";
            resumenLista.textContent = `0 de ${pedidos.length} pedidos`;
        } else {
            resumenLista.textContent = visibles.length === pedidos.length
                ? `${pedidos.length} pedido${pedidos.length === 1 ? "" : "s"} en total`
                : `${visibles.length} de ${pedidos.length} pedidos`;
        }
    }

    // ============================================================
    // Carga de datos
    // ============================================================
    async function cargarPedidos({ silencioso = false } = {}) {
        if (!silencioso) {
            cargando = true;
            render();
        }

        try {
            const datos = await solicitar(API);
            pedidos = Array.isArray(datos) ? datos : [];
        } finally {
            cargando = false;
            render();
        }
    }

    // ============================================================
    // Crear pedido
    // ============================================================
    formulario.addEventListener("submit", async (evento) => {
        evento.preventDefault();
        ocultarError(errorFormulario);

        if (!formulario.reportValidity()) {
            return;
        }

        const datos = {
            cliente: cliente.value.trim(),
            producto: producto.value.trim(),
            cantidad: Number(cantidad.value)
        };

        if (!datos.cliente || !datos.producto) {
            mostrarError(errorFormulario, "El cliente y el producto son obligatorios.");
            return;
        }

        if (!Number.isInteger(datos.cantidad) || datos.cantidad < 1) {
            mostrarError(errorFormulario, "La cantidad debe ser un número mayor que cero.");
            return;
        }

        cambiarBoton(botonCrear, true, "Registrando...", "Registrar pedido");

        try {
            await solicitar(`${API}?conClave=${conClave.checked}`, {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(datos)
            });

            formulario.reset();
            conClave.checked = false;
            cantidad.value = "1";
            cliente.focus();
            mostrarToast("Pedido registrado correctamente.", "exito");
            await cargarPedidos({ silencioso: true });
        } catch (error) {
            mostrarError(errorFormulario, error.message);
        } finally {
            cambiarBoton(botonCrear, false, "Registrando...", "Registrar pedido");
        }
    });

    // ============================================================
    // Editar pedido
    // ============================================================
    function abrirEdicion(pedido) {
        ocultarError(errorEdicion);
        edicionId.value = String(pedido.pedidoId);
        edicionReferencia.textContent = `#${pedido.pedidoId}`;
        edicionCliente.value = pedido.cliente ?? "";
        edicionProducto.value = pedido.producto ?? "";
        edicionCantidad.value = String(pedido.cantidad ?? 1);
        edicionEstado.value = ETIQUETAS_ESTADO[pedido.estado] ? pedido.estado : "PENDIENTE";
        dialogoEdicion.showModal();
        edicionCliente.focus();
    }

    function cerrarEdicion() {
        dialogoEdicion.close();
        ocultarError(errorEdicion);
    }

    formularioEdicion.addEventListener("submit", async (evento) => {
        evento.preventDefault();
        ocultarError(errorEdicion);

        if (!formularioEdicion.reportValidity()) {
            return;
        }

        const id = edicionId.value;
        const datos = {
            cliente: edicionCliente.value.trim(),
            producto: edicionProducto.value.trim(),
            cantidad: Number(edicionCantidad.value),
            estado: edicionEstado.value
        };

        if (!datos.cliente || !datos.producto) {
            mostrarError(errorEdicion, "El cliente y el producto son obligatorios.");
            return;
        }

        if (!Number.isInteger(datos.cantidad) || datos.cantidad < 1) {
            mostrarError(errorEdicion, "La cantidad debe ser un número mayor que cero.");
            return;
        }

        cambiarBoton(botonGuardar, true, "Guardando...", "Guardar cambios");

        try {
            await solicitar(`${API}/${encodeURIComponent(id)}`, {
                method: "PUT",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(datos)
            });
            cerrarEdicion();
            mostrarToast("Pedido actualizado correctamente.", "exito");
            await cargarPedidos({ silencioso: true });
        } catch (error) {
            mostrarError(errorEdicion, error.message);
        } finally {
            cambiarBoton(botonGuardar, false, "Guardando...", "Guardar cambios");
        }
    });

    // ============================================================
    // Eliminar pedido
    // ============================================================
    function abrirEliminar(pedido) {
        pedidoParaEliminar = pedido;
        eliminarReferencia.textContent = `#${pedido.pedidoId}`;
        eliminarCliente.textContent = pedido.cliente;
        dialogoEliminar.showModal();
        botonEliminar.focus();
    }

    function cerrarEliminar() {
        dialogoEliminar.close();
        pedidoParaEliminar = null;
    }

    formularioEliminar.addEventListener("submit", async (evento) => {
        evento.preventDefault();

        if (!pedidoParaEliminar) {
            return;
        }

        const id = pedidoParaEliminar.pedidoId;
        cambiarBoton(botonEliminar, true, "Eliminando...", "Eliminar pedido");

        try {
            await solicitar(`${API}/${encodeURIComponent(id)}`, { method: "DELETE" });
            cerrarEliminar();
            mostrarToast("Pedido eliminado.", "exito");
            await cargarPedidos({ silencioso: true });
        } catch (error) {
            mostrarToast(error.message, "error");
        } finally {
            cambiarBoton(botonEliminar, false, "Eliminando...", "Eliminar pedido");
        }
    });

    // ============================================================
    // Eventos
    // ============================================================
    cuerpo.addEventListener("click", (evento) => {
        const boton = evento.target.closest("button[data-accion]");
        if (!boton) {
            return;
        }

        const pedido = pedidos.find(
            (elemento) => String(elemento.pedidoId) === boton.dataset.id
        );

        if (!pedido) {
            return;
        }

        if (boton.dataset.accion === "editar") {
            abrirEdicion(pedido);
        } else if (boton.dataset.accion === "eliminar") {
            abrirEliminar(pedido);
        }
    });

    buscar.addEventListener("input", render);
    botonActualizar.addEventListener("click", async () => {
        try {
            await cargarPedidos();
            mostrarToast("Listado actualizado.", "exito");
        } catch (error) {
            mostrarToast(error.message, "error");
        }
    });

    document.querySelectorAll("[data-cerrar-edicion]").forEach((boton) => {
        boton.addEventListener("click", cerrarEdicion);
    });

    document.querySelectorAll("[data-cerrar-eliminar]").forEach((boton) => {
        boton.addEventListener("click", cerrarEliminar);
    });

    [dialogoEdicion, dialogoEliminar].forEach((dialogo) => {
        dialogo.addEventListener("click", (evento) => {
            if (evento.target === dialogo) {
                dialogo.close();
            }
        });
    });

    dialogoEliminar.addEventListener("close", () => {
        pedidoParaEliminar = null;
    });

    // ============================================================
    // Inicialización
    // ============================================================
    cargarPedidos().catch(() => {
        mostrarToast(
            "No fue posible cargar los pedidos. Revisa la conexión con el servidor.",
            "error"
        );
    });
});
