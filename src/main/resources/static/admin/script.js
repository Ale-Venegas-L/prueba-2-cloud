"use strict";

document.addEventListener("DOMContentLoaded", () => {
    // ==========================================
    // 1. ELEMENTOS DEL PANEL
    // ==========================================
    const formulario = document.getElementById("form-admin");
    const selectorOperacion = document.getElementById("operacion");
    const camposAdmin = document.getElementById("campos-admin");
    const botonEjecutar = document.getElementById("btn-ejecutar");
    const resultadoDiv = document.getElementById("resultado");

    // ==========================================
    // 2. DIRECCIONES DE LA API
    // ==========================================
    const API = "/api/admin/kafka";
    const API_CSRF = "/admin/csrf";

    // ==========================================
    // 3. DEFINICION DE CAMPOS
    // ==========================================
    const definicionCampos = {
        nombre: {
            etiqueta: "Nombre del tópico",
            tipo: "text",
            marcador: "ej: pedidos-nuevos",
            maxLongitud: 249
        },
        particiones: {
            etiqueta: "Número de particiones",
            tipo: "number",
            minimo: 1,
            maximo: 20,
            valor: 3
        },
        replicas: {
            etiqueta: "Factor de replicación",
            tipo: "number",
            minimo: 1,
            maximo: 1,
            valor: 1
        },
        dias: {
            etiqueta: "Retención en días",
            tipo: "number",
            minimo: 1,
            maximo: 30,
            valor: 7
        }
    };

    // ==========================================
    // 4. OPERACIONES DISPONIBLES
    // ==========================================
    const operaciones = {
        list: {
            titulo: "Listar tópicos",
            metodo: "GET",
            ruta: "/topicos",
            campos: []
        },
        consult: {
            titulo: "Consultar particiones y réplicas",
            metodo: "GET",
            ruta: "/topicos/{nombre}",
            campos: ["nombre"]
        },
        crear: {
            titulo: "Crear tópico",
            metodo: "POST",
            ruta: "/topicos",
            campos: ["nombre", "particiones", "replicas"],
            cuerpo: (valores) => ({
                nombre: valores.nombre,
                particiones: valores.particiones,
                replicas: valores.replicas
            })
        },
        config: {
            titulo: "Consultar configuraciones",
            metodo: "GET",
            ruta: "/topicos/{nombre}/configuracion",
            campos: ["nombre"]
        },
        ret: {
            titulo: "Modificar retención",
            metodo: "PUT",
            ruta: "/topicos/{nombre}/retencion",
            campos: ["nombre", "dias"],
            cuerpo: (valores) => ({ dias: valores.dias })
        }
    };

    // ==========================================
    // 5. CREAR UN CAMPO DEL FORMULARIO
    // ==========================================
    function crearCampo(clave) {
        const definicion = definicionCampos[clave];

        const contenedor = document.createElement("div");
        contenedor.className = "field";

        const etiqueta = document.createElement("label");
        etiqueta.htmlFor = `campo-${clave}`;
        etiqueta.textContent = definicion.etiqueta;

        const entrada = document.createElement("input");
        entrada.id = `campo-${clave}`;
        entrada.name = clave;
        entrada.type = definicion.tipo;
        entrada.required = true;
        entrada.autocomplete = "off";

        if (definicion.tipo === "number") {
            entrada.min = String(definicion.minimo);
            entrada.max = String(definicion.maximo);
            entrada.step = "1";
            entrada.value = String(definicion.valor);
        }
        if (definicion.marcador) {
            entrada.placeholder = definicion.marcador;
        }
        if (definicion.maxLongitud) {
            entrada.maxLength = definicion.maxLongitud;
        }

        contenedor.append(etiqueta, entrada);
        return contenedor;
    }

    // ==========================================
    // 6. MOSTRAR LOS CAMPOS DE LA OPERACION
    // ==========================================
    function mostrarCampos() {
        const operacion = operaciones[selectorOperacion.value];
        camposAdmin.replaceChildren();

        if (!operacion) {
            botonEjecutar.disabled = true;
            return;
        }

        for (const clave of operacion.campos) {
            camposAdmin.appendChild(crearCampo(clave));
        }
        botonEjecutar.disabled = false;
    }

    // ==========================================
    // 7. LEER Y VALIDAR LOS VALORES
    // ==========================================
    function leerValores(operacion) {
        const valores = {};

        for (const clave of operacion.campos) {
            const entrada = document.getElementById(`campo-${clave}`);
            valores[clave] = entrada ? entrada.value.trim() : "";
        }

        if (operacion.campos.includes("nombre")) {
            const nombre = valores.nombre;
            if (!/^[a-zA-Z0-9._-]{1,249}$/.test(nombre)
                || nombre === "." || nombre === "..") {
                throw new Error("El nombre del tópico no es válido.");
            }
        }

        if (operacion.campos.includes("particiones")) {
            const particiones = Number(valores.particiones);
            if (!Number.isInteger(particiones)
                || particiones < 1 || particiones > 20) {
                throw new Error("Las particiones deben estar entre 1 y 20.");
            }
            valores.particiones = particiones;
        }

        if (operacion.campos.includes("replicas")) {
            const replicas = Number(valores.replicas);
            if (replicas !== 1) {
                throw new Error("Este laboratorio utiliza replicación 1.");
            }
            valores.replicas = replicas;
        }

        if (operacion.campos.includes("dias")) {
            const dias = Number(valores.dias);
            if (!Number.isInteger(dias) || dias < 1 || dias > 30) {
                throw new Error("La retención debe estar entre 1 y 30 días.");
            }
            valores.dias = dias;
        }

        return valores;
    }

    // ==========================================
    // 8. OBTENER EL TOKEN CSRF
    // ==========================================
    async function obtenerCsrf() {
        const respuesta = await fetch(API_CSRF, {
            method: "GET",
            credentials: "same-origin",
            headers: { "Accept": "application/json" },
            cache: "no-store"
        });

        if (!respuesta.ok) {
            throw new Error(
                `No fue posible obtener el token CSRF (HTTP ${respuesta.status}).`
            );
        }

        const datos = await respuesta.json();
        if (!datos || !datos.token || !datos.headerName) {
            throw new Error("La respuesta del servidor no contiene un CSRF válido.");
        }
        return datos;
    }

    // ==========================================
    // 9. EJECUTAR LA PETICION A LA API
    // ==========================================
    async function ejecutarPeticion(operacion, valores) {
        const ruta = operacion.ruta.replace(
            "{nombre}",
            encodeURIComponent(valores.nombre || "")
        );

        const opciones = {
            method: operacion.metodo,
            credentials: "same-origin",
            headers: { "Accept": "application/json" },
            cache: "no-store"
        };

        // Las operaciones que modifican estado requieren CSRF.
        if (operacion.cuerpo) {
            const csrf = await obtenerCsrf();
            opciones.headers["Content-Type"] = "application/json";
            opciones.headers[csrf.headerName] = csrf.token;
            opciones.body = JSON.stringify(operacion.cuerpo(valores));
        }

        const respuesta = await fetch(API + ruta, opciones);

        let datos = null;
        const tipoContenido = respuesta.headers.get("content-type") || "";
        if (tipoContenido.includes("application/json")) {
            try {
                datos = await respuesta.json();
            } catch {
                datos = null;
            }
        }

        if (!respuesta.ok) {
            const mensajes = {
                401: "La sesión no está autenticada. Inicia sesión nuevamente.",
                403: "Acceso denegado. Verifica tus permisos o el token CSRF.",
                404: "El recurso solicitado no existe.",
                409: "El tópico ya existe.",
                503: "El servicio Kafka no está disponible."
            };
            const mensaje = (datos && datos.error)
                || mensajes[respuesta.status]
                || `Error HTTP ${respuesta.status}`;
            throw new Error(mensaje);
        }

        if (datos === null) {
            throw new Error(
                "El servidor no devolvió JSON. Verifica que la sesión siga activa."
            );
        }

        return datos;
    }

    // ==========================================
    // 10. MOSTRAR EL RESULTADO
    // ==========================================
    function mostrarResultado(mensaje, correcto) {
        resultadoDiv.textContent = mensaje;
        resultadoDiv.className = correcto
            ? "resultado exito"
            : "resultado error";
        resultadoDiv.style.display = "block";
    }

    // ==========================================
    // 11. EJECUTAR LA OPERACION SELECCIONADA
    // ==========================================
    async function ejecutarOperacion(evento) {
        evento.preventDefault();

        const operacion = operaciones[selectorOperacion.value];
        if (!operacion) {
            return;
        }

        let valores;
        try {
            valores = leerValores(operacion);
        } catch (error) {
            mostrarResultado(error.message, false);
            return;
        }

        botonEjecutar.disabled = true;
        resultadoDiv.className = "resultado";
        resultadoDiv.textContent = `Ejecutando: ${operacion.titulo}...`;
        resultadoDiv.style.display = "block";

        try {
            const datos = await ejecutarPeticion(operacion, valores);
            mostrarResultado(
                "Operación exitosa:\n" + JSON.stringify(datos, null, 2),
                true
            );
        } catch (error) {
            mostrarResultado("Error: " + error.message, false);
        } finally {
            botonEjecutar.disabled = false;
        }
    }

    // ==========================================
    // 12. EVENTOS E INICIALIZACION
    // ==========================================
    selectorOperacion.addEventListener("change", mostrarCampos);
    formulario.addEventListener("submit", ejecutarOperacion);

    mostrarCampos();
});
