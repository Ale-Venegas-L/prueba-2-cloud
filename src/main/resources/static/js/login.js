/*
 * Prepara el formulario de acceso: obtiene el token CSRF de la sesion y
 * muestra los mensajes de error o cierre de sesion que envia Spring Security.
 */
"use strict";

document.addEventListener("DOMContentLoaded", () => {
    const formulario = document.getElementById("form-login");
    const token = document.getElementById("csrf-token");
    const error = document.getElementById("login-error");
    const boton = document.getElementById("btn-login");
    const parametros = new URLSearchParams(window.location.search);

    if (parametros.has("error")) {
        mostrarError("Usuario o clave incorrectos.");
    } else if (parametros.has("logout")) {
        mostrarError("La sesión se cerró correctamente.");
    }

    function mostrarError(mensaje) {
        error.textContent = mensaje;
        error.hidden = false;
    }

    async function obtenerToken() {
        const respuesta = await fetch("/login/csrf", {
            credentials: "same-origin",
            cache: "no-store",
            headers: { Accept: "application/json" }
        });

        if (!respuesta.ok) {
            throw new Error(`HTTP ${respuesta.status}`);
        }

        const datos = await respuesta.json();
        if (!datos || typeof datos.token !== "string" || !datos.token) {
            throw new Error("Token CSRF inválido.");
        }
        return datos.token;
    }

    obtenerToken()
        .then((valor) => {
            token.value = valor;
            boton.disabled = false;
        })
        .catch(() => {
            mostrarError("No fue posible preparar el formulario de acceso.");
        });

    formulario.addEventListener("submit", () => {
        boton.disabled = true;
        boton.textContent = "Ingresando...";
    });
});
