/*
* ==========================================
* MINIPEDIDOS V2 - SESION 3 - PARTE 3
* PASO 5.17 - USUARIO Y CIERRE DE SESION
* ==========================================
*
* Funcionalidades:
* 1. Listar topicos
* 2. Consultar particiones y replicas
* 3. Consultar configuraciones
* 4. Crear topicos con Spring Security y CSRF
* 5. Mostrar usuario conectado y roles
* 6. Cerrar sesion con proteccion CSRF
* 7. Modificar retencion
*/
"use strict";
document.addEventListener("DOMContentLoaded", () => {
    // ==========================================
    // 1. ELEMENTOS DE ADMINISTRACION KAFKA
    // ==========================================
    const formulario =
        document.getElementById("form-administracion");
    const operacion =
        document.getElementById("operacion");
    const grupoTopico =
        document.getElementById("grupo-topico");
    const grupoParticiones =
        document.getElementById("grupo-particiones");
    const grupoReplicas =
        document.getElementById("grupo-replicas");
    const grupoRetencion =
        document.getElementById("grupo-retencion");
    const nombreTopico =
        document.getElementById("topico");
    const particiones =
        document.getElementById("particiones");
    const replicas =
        document.getElementById("replicas");
    const retencion =
        document.getElementById("retencion");
    const boton =
        document.getElementById("btn-ejecutar");
    const estado =
        document.getElementById("estado-operacion");
    const cuerpoTabla =
        document.getElementById("cuerpo-resultados");
    const detalle =
        document.getElementById("detalle-resultados");
    // ==========================================
    // 2. ELEMENTOS DE SESION Y SEGURIDAD
    // ==========================================
    const nombreUsuario =
        document.getElementById("nombre-usuario");
    const rolUsuario =
        document.getElementById("rol-usuario");
    const formularioLogout =
        document.getElementById("form-cerrar-sesion");
    const botonLogout =
        document.getElementById("btn-cerrar-sesion");
    const csrfLogout =
        document.getElementById("csrf-logout");
    // ==========================================
    // 3. DIRECCIONES DE LAS API
    // ==========================================
    const API = "/api/admin/kafka";
    const API_CSRF = "/admin/csrf";
    const API_USUARIO = "/admin/usuario";
    const operacionesDisponibles = [
        "listar",
        "consultar",
        "configuracion",
        "crear",
        "retencion"
    ];
    // ==========================================
    // 4. ACTUALIZAR EL FORMULARIO KAFKA
    // ==========================================
    function actualizarFormulario() {
        const seleccion = operacion.value;
        const esCreacion = seleccion === "crear";
        const esRetencion = seleccion === "retencion";
        grupoTopico.hidden =
            seleccion === "listar";
        grupoParticiones.hidden =
            !esCreacion;
        grupoReplicas.hidden =
            !esCreacion;
        grupoRetencion.hidden =
            !esRetencion;
        nombreTopico.required =
            seleccion !== "listar";
        particiones.required =
            esCreacion;
        replicas.required =
            esCreacion;
        retencion.required =
            esRetencion;
        boton.disabled =
            !operacionesDisponibles.includes(seleccion);
        cuerpoTabla.replaceChildren();
        detalle.textContent = "";
        estado.className = "";
        estado.textContent = boton.disabled
            ? "Esta operación todavía no está disponible."
            : "Operación lista para ejecutar.";
    }
    // ==========================================
    // 5. AGREGAR RESULTADOS A LA TABLA
    // ==========================================
    function agregarFila(
        nombre,
        cantidad,
        replicasTexto) {
        const fila = document.createElement("tr");
        const valores = [
            nombre,
            cantidad,
            replicasTexto
        ];
        for (const valor of valores) {
            const celda = document.createElement("td");
            celda.textContent = String(valor);
            fila.appendChild(celda);
        }
        cuerpoTabla.appendChild(fila);
    }
    // ==========================================
    // 6. PROCESAR RESPUESTAS HTTP
    // ==========================================
    async function procesarRespuesta(respuesta) {
        const tipoContenido =
            respuesta.headers.get("content-type") || "";
        let datos = null;
        if (tipoContenido.includes("application/json")) {
            datos = await respuesta.json();
        }
        if (!respuesta.ok) {
            let mensaje =
                `Error HTTP ${respuesta.status}`;
            if (respuesta.status === 401) {
                mensaje =
                    "La sesión no está autenticada. Inicia sesión nuevamente.";
            } else if (respuesta.status === 403) {
                mensaje =
                    "Acceso denegado. Verifica tus permisos o CSRF.";
            } else if (respuesta.status === 404) {
                mensaje =
                    "El recurso solicitado no existe.";
            } else if (respuesta.status === 409) {
                mensaje = "El tópico ya existe.";
            } else if (respuesta.status === 503) {
                mensaje =
                    "El servicio Kafka no está disponible.";
            }
            if (datos && datos.error) {
                mensaje = datos.error;
            }
            throw new Error(mensaje);
        }
        if (!tipoContenido.includes("application/json")) {
            throw new Error(
                "El servidor no devolvió JSON. Verifica que la sesión siga activa."
            );
        }
        return datos;
    }
    // ==========================================
    // 7. CONSULTAS GET AUTENTICADAS
    // ==========================================
    async function consultarAPI(ruta) {
        const respuesta = await fetch(ruta, {
            method: "GET",
            credentials: "same-origin",
            headers: {
                "Accept": "application/json"
            },
            cache: "no-store"
        });
        return await procesarRespuesta(respuesta);
    }
    // ==========================================
    // 8. OBTENER TOKEN CSRF
    // ==========================================
    async function obtenerCSRF() {
        const datos = await consultarAPI(API_CSRF);
        if (
            !datos ||
            typeof datos.token !== "string" ||
            !datos.token ||
            typeof datos.headerName !== "string" ||
            !datos.headerName ||
            typeof datos.parameterName !== "string" ||
            !datos.parameterName
        ) {
            throw new Error(
                "No fue posible obtener el token CSRF."
            );
        }
        return {
            token: datos.token,
            headerName: datos.headerName,
            parameterName: datos.parameterName
        };
    }
    // ==========================================
    // 9. MOSTRAR USUARIO Y ROLES
    // ==========================================
    async function cargarUsuario() {
        const datos = await consultarAPI(API_USUARIO);
        if (
            !datos ||
            typeof datos.usuario !== "string" ||
            !Array.isArray(datos.roles)
        ) {
            throw new Error(
                "La información del usuario no es válida."
            );
        }
        nombreUsuario.textContent =
            datos.usuario;
        rolUsuario.textContent =
            "Rol: " + datos.roles.join(", ");
        return datos;
    }
    // ==========================================
    // 10. PREPARAR CIERRE DE SESION
    // ==========================================
    async function prepararCerrarSesion() {
        botonLogout.disabled = true;
        // Obtener token CSRF de la sesion
        const csrf = await obtenerCSRF();
        // Configurar el formulario POST /logout
        csrfLogout.name = csrf.parameterName;
        csrfLogout.value = csrf.token;
        // El navegador enviara el token como
        // campo del formulario al cerrar sesion.
        botonLogout.disabled = false;
    }
    // ==========================================
    // 11. INICIALIZAR INFORMACION DE SESION
    // ==========================================
    async function inicializarSesion() {
        nombreUsuario.textContent =
            "Cargando...";
        rolUsuario.textContent =
            "Verificando permisos...";
        botonLogout.disabled = true;
        try {
            await cargarUsuario();
            await prepararCerrarSesion();
            console.log(
                "MiniPedidos V2: información de sesión cargada."
            );
        } catch (error) {
            rolUsuario.textContent =
                "No fue posible verificar la sesión.";
            botonLogout.disabled = true;
            console.error(
                "Error al cargar la sesión:",
                error.message
            );
        }
    }
    // ==========================================
    // 12. VALIDAR NOMBRE DEL TOPICO
    // ==========================================
    function obtenerNombreTopico() {
        const nombre = nombreTopico.value.trim();
        if (
            !/^[a-zA-Z0-9._-]{1,249}$/.test(nombre) ||
            nombre === "." ||
            nombre === ".."
        ) {
            throw new Error(
                "Nombre de tópico no válido."
            );
        }
        return nombre;
    }
    // ==========================================
    // 13. CREAR TOPICO EN KAFKA
    // ==========================================
    async function crearTopico() {
        const nombre = obtenerNombreTopico();
        const cantidadParticiones =
            Number(particiones.value);
        const factorReplicacion =
            Number(replicas.value);
        if (
            !Number.isInteger(cantidadParticiones) ||
            cantidadParticiones < 1 ||
            cantidadParticiones > 20
        ) {
            throw new Error(
                "Las particiones deben estar entre 1 y 20."
            );
        }
        if (
            !Number.isInteger(factorReplicacion) ||
            factorReplicacion < 1 ||
            factorReplicacion > 3
        ) {
            throw new Error(
                "El factor de replicación debe estar entre 1 y 3."
            );
        }
        // Obtener CSRF para la operacion POST
        const csrf = await obtenerCSRF();
        const respuesta = await fetch(
            `${API}/topicos`,
            {
                method: "POST",
                credentials: "same-origin",
                headers: {
                    "Content-Type": "application/json",
                    "Accept": "application/json",
                    [csrf.headerName]: csrf.token
                },
                body: JSON.stringify({
                    nombre: nombre,
                    particiones: cantidadParticiones,
                    replicas: factorReplicacion
                }),
                cache: "no-store"
            }
        );
        return await procesarRespuesta(respuesta);
    }
    // ==========================================
    // 13.1 MODIFICAR RETENCION DE TOPICO
    // ==========================================
    async function modificarRetencion() {
        const nombre = obtenerNombreTopico();
        const dias = Number(retencion.value);
        if (!Number.isInteger(dias) || dias < 1 || dias > 30) {
            throw new Error("La retención debe estar entre 1 y 30 días.");
        }
        const csrf = await obtenerCSRF();
        const respuesta = await fetch(
            `${API}/topicos/${encodeURIComponent(nombre)}/retencion`, {
            method: "PUT",
            credentials: "same-origin",
            headers: {
                "Content-Type": "application/json",
                "Accept": "application/json",
                [csrf.headerName]: csrf.token
            },
            body: JSON.stringify({ dias: dias }),
            cache: "no-store"
        }
        );
        return await procesarRespuesta(respuesta);
    }
    // ==========================================
    // 14. EJECUTAR OPERACIONES KAFKA
    // ==========================================
    async function ejecutarOperacion(evento) {
        evento.preventDefault();
        const seleccion = operacion.value;
        if (!operacionesDisponibles.includes(seleccion)) {
            return;
        }
        if (!formulario.reportValidity()) {
            return;
        }
        boton.disabled = true;
        estado.className = "";
        estado.textContent =
            seleccion === "crear"
                ? "Creando tópico en Kafka..."
                : seleccion === "retencion"
                    ? "Modificando retención..."
                    : "Consultando Kafka...";
        cuerpoTabla.replaceChildren();
        detalle.textContent = "";
        try {
            // ----------------------------------
            // OPERACION 1: LISTAR TOPICOS
            // ----------------------------------
            if (seleccion === "listar") {
                const nombres = await consultarAPI(
                    `${API}/topicos`
                );
                for (const nombre of nombres) {
                    agregarFila(
                        nombre,
                        "—",
                        "—"
                    );
                }
                estado.textContent =
                    `Consulta exitosa: ${nombres.length} tópicos encontrados.`;
                // ----------------------------------
                // OPERACION 2: CONSULTAR PARTICIONES
                // ----------------------------------
            } else if (seleccion === "consultar") {
                const nombre = obtenerNombreTopico();
                const datos = await consultarAPI(
                    `${API}/topicos/${encodeURIComponent(nombre)}`
                );
                for (const p of datos.particiones) {
                    agregarFila(
                        `${datos.nombre} / P${p.particion}`,
                        `Líder: ${p.lider}`,
                        `Réplicas: ${p.replicas.join(", ")}`
                    );
                }
                detalle.textContent =
                    JSON.stringify(datos, null, 2);
                estado.textContent =
                    `Consulta exitosa: ${datos.cantidadParticiones} particiones.`;
                // ----------------------------------
                // OPERACION 3: CONSULTAR CONFIGURACION
                // ----------------------------------
            } else if (seleccion === "configuracion") {
                const nombre = obtenerNombreTopico();
                const datos = await consultarAPI(
                    `${API}/topicos/${encodeURIComponent(nombre)}/configuracion`
                );
                for (const [clave, valor] of Object.entries(datos)) {
                    agregarFila(
                        clave,
                        valor, ""
                    );
                }
                detalle.textContent =
                    JSON.stringify(datos, null, 2);
                estado.textContent =
                    `Configuración consultada correctamente: ${nombre}`;
                // ----------------------------------
                // OPERACION 4: CREAR TOPICO
                // ----------------------------------
            } else if (seleccion === "crear") {
                const datos = await crearTopico();
                agregarFila(
                    datos.nombre,
                    datos.particiones,
                    datos.replicas
                );
                detalle.textContent =
                    JSON.stringify(datos, null, 2);
                estado.textContent =
                    `Tópico ${datos.nombre} creado correctamente.`;
                // ----------------------------------
                // OPERACION 5: MODIFICAR RETENCION
                // ----------------------------------
            } else if (seleccion === "retencion") {
                const datos = await modificarRetencion();
                agregarFila(
                    datos.nombre,
                    `${datos.dias} día(s)`,
                    `${datos.retencionMs} ms`
                );
                detalle.textContent =
                    JSON.stringify(datos, null, 2);
                estado.textContent =
                    `Retención actualizada a ${datos.dias} día(s) para ${datos.nombre}.`;
            }
            estado.className = "mensaje-exito";
        } catch (error) {
            estado.textContent = error.message;
            estado.className = "mensaje-error";
        } finally {
            boton.disabled =
                !operacionesDisponibles.includes(
                    operacion.value
                );
        }
    }
    // ==========================================
    // 15. EVENTOS
    // ==========================================
    operacion.addEventListener(
        "change",
        actualizarFormulario
    );
    formulario.addEventListener(
        "submit",
        ejecutarOperacion
    );
    formularioLogout.addEventListener(
        "submit",
        (evento) => {
            // Evitar cerrar sesion sin CSRF
            if (!csrfLogout.value) {
                evento.preventDefault();
                console.error(
                    "No hay token CSRF para cerrar sesión."
                );
                return;
            }
            botonLogout.disabled = true;
        }
    );
    // ==========================================
    // 16. INICIALIZACION GENERAL
    // ==========================================
    actualizarFormulario();
    inicializarSesion();
    console.log(
        "MiniPedidos V2: dashboard inicializado."
    );
});