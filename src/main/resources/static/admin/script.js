const formAdmin = document.getElementById("form-admin");
const selectOp = document.getElementById("operacion");
const camposDiv = document.getElementById("campos-admin");
const resultadoDiv = document.createElement("div");
resultadoDiv.setAttribute("role", "status");
resultadoDiv.setAttribute("aria-live", "polite");
document.body.appendChild(resultadoDiv);

const operations = {
    list: { title: "Listar tópicos", endpoint: "/api/admin/kafka/topicos", method: "GET", needsName: false },
    consult: { title: "Consultar particiones y réplicas", endpoint: "/api/admin/kafka/topicos/{nombre}", method: "GET", needsName: true },
    crear: { title: "Crear tópico", endpoint: "/api/admin/kafka/topicos", method: "POST", needsName: true },
    config: { title: "Consultar configuraciones", endpoint: "/api/admin/kafka/topicos/{nombre}/configuracion", method: "GET", needsName: true },
    ret: { title: "Modificar retención", endpoint: "/api/admin/kafka/topicos/{nombre}/configuracion", method: "GET", needsName: true }
};

function crearCampoNombre(op) {
    if (operations[op].needsName) {
        const div = document.createElement("div");
        div.className = "field";
        div.innerHTML = `<label for="nombre-topico">Nombre del topic</label><input type="text" id="nombre-topico" class="field-input" required placeholder="ej: pedidos-nuevos">`;
        return div;
    }
    return null;
}

function showField(op) {
    camposDiv.innerHTML = "";
    const opData = operations[op];
    const titleLabel = document.getElementById("operacion-label");
    if (titleLabel) titleLabel.textContent = opData.title;

    if (opData.needsName) {
        const nombreCampo = crearCampoNombre(op);
        if (nombreCampo) camposDiv.appendChild(nombreCampo);
    }
}

async function consultAPI(url, method = "GET", body = null) {
    const headers = { "Content-Type": "application/json" };
    const options = { method, headers };
    if (body) options.body = JSON.stringify(body);

    const resp = await fetch(url, options);
    if (!resp.ok) {
        throw new Error("HTTP " + resp.status);
    }
    return await resp.json();
}

function mostrarResultado(mensaje, correcto) {
    resultadoDiv.textContent = mensaje;
    resultadoDiv.className = correcto ? "exito" : "error";
    resultadoDiv.style.display = "block";
    setTimeout(() => resultadoDiv.style.display = "none", 5000);
}

selectOp.addEventListener("change", () => {
    const op = selectOp.value;
    showField(op);
    resultadoDiv.style.display = "none");
});

formAdmin.addEventListener("submit", async (e) => {
    e.preventDefault();
    const op = selectOp.value;
    const opData = operations[op];
    const nombre = document.getElementById("nombre-topico")?.value.trim() || "";

    if (opData.needsName && (!nombre)) {
        mostrarResultado("Ingrese el nombre del topic.", false);
        return;
    }

    let url = opData.endpoint.replace("{nombre}", nombre);
    try {
        const result = await consultAPI(url, opData.method);
        mostrarResultado("Operación exitosa: " + JSON.stringify(result), true);
    } catch (error) {
        mostrarResultado("Error: " + error.message, false);
    }
});

// Inicializar al cargar
document.dispatchEvent(new Event("change"));