const API = '/api/parqueadero';
const AUTH_API = '/api/auth';
const dinero = new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 0 });

let tarifas = { CARRO: 0, MOTO: 0 };
let vehiculosDentro = [];
let sesion = JSON.parse(sessionStorage.getItem('parqueaderoSesion') || 'null');

// ---------- Utilidades ----------

function esc(texto) {
    const d = document.createElement('div');
    d.textContent = texto ?? '';
    return d.innerHTML;
}

function fechaHora(iso) {
    return iso ? new Date(iso).toLocaleString('es-CO', { dateStyle: 'short', timeStyle: 'short' }) : '-';
}

function duracion(desdeIso, hastaMs = Date.now()) {
    const min = Math.max(0, Math.floor((hastaMs - new Date(desdeIso).getTime()) / 60000));
    const h = Math.floor(min / 60);
    return h > 0 ? `${h} h ${min % 60} min` : `${min} min`;
}

function cobroEstimado(reg) {
    const min = Math.max(0, Math.floor((Date.now() - new Date(reg.horaEntrada).getTime()) / 60000));
    const horas = Math.max(1, Math.ceil(min / 60));
    return horas * (tarifas[reg.tipo] || 0);
}

function nombreTipo(tipo) {
    return tipo === 'CARRO' ? 'Carro' : 'Moto';
}

async function api(ruta, opciones = {}) {
    const resp = await fetch(API + ruta, {
        headers: { 'Content-Type': 'application/json' },
        ...opciones
    });
    const cuerpo = await resp.json().catch(() => null);
    if (!resp.ok) {
        throw new Error(cuerpo?.mensaje || 'Ocurrio un error inesperado');
    }
    return cuerpo;
}

async function auth(ruta, opciones = {}) {
    const resp = await fetch(AUTH_API + ruta, {
        headers: { 'Content-Type': 'application/json' },
        ...opciones
    });
    const cuerpo = await resp.json().catch(() => null);
    if (!resp.ok) throw new Error(cuerpo?.message || cuerpo?.mensaje || 'No se pudo completar la operacion');
    return cuerpo;
}

function mostrarAcceso(registro = false) {
    document.getElementById('vista-acceso').classList.toggle('d-none', registro);
    document.getElementById('vista-registro').classList.toggle('d-none', !registro);
}

function aplicarSesion() {
    const autenticado = Boolean(sesion);
    document.getElementById('vista-acceso').classList.toggle('d-none', autenticado);
    document.getElementById('vista-registro').classList.add('d-none');
    document.getElementById('vista-parqueadero').classList.toggle('d-none', !autenticado);
    document.getElementById('panel-usuarios-admin').classList.toggle('d-none', sesion?.rol !== 'ADMIN');
    document.getElementById('panel-operaciones').classList.toggle('d-none', sesion?.rol !== 'ADMIN');
    document.getElementById('btn-borrar-historial').classList.toggle('d-none', sesion?.rol !== 'ADMIN');
    document.getElementById('usuario-activo').classList.toggle('d-none', !autenticado);
    document.getElementById('btn-cambiar-cuenta').classList.toggle('d-none', !autenticado);
    if (autenticado) {
        document.getElementById('usuario-activo').textContent = `${sesion.usuario} · ${sesion.rol}`;
    }
}

function alerta(mensaje, tipo = 'success') {
    const cont = document.getElementById('alertas');
    const div = document.createElement('div');
    div.className = `alert alert-${tipo} alert-dismissible fade show`;
    div.innerHTML = `${esc(mensaje)}<button type="button" class="btn-close" data-bs-dismiss="alert"></button>`;
    cont.replaceChildren(div);
    setTimeout(() => div.remove(), 6000);
}

// ---------- Pintar datos ----------

function pintarResumen(resumen) {
    resumen.tipos.forEach(t => {
        tarifas[t.tipo] = Number(t.tarifaHora);
        const clave = t.tipo === 'CARRO' ? 'carros' : 'motos';
        document.getElementById(`${clave}-disp`).textContent = t.disponibles;
        document.getElementById(`${clave}-detalle`).textContent = `disponibles de ${t.total}`;
        const barra = document.getElementById(`${clave}-barra`);
        const pct = t.total ? Math.round((t.ocupados / t.total) * 100) : 0;
        barra.style.width = pct + '%';
        barra.classList.toggle('lleno', pct >= 90);
    });
    document.getElementById('ingresos').textContent = dinero.format(Number(resumen.ingresosHoy));
    document.getElementById('tarifas').textContent =
        `Hora: carro ${dinero.format(tarifas.CARRO)} · moto ${dinero.format(tarifas.MOTO)}`;
}

function pintarDentro() {
    const tbody = document.getElementById('tabla-dentro');
    document.getElementById('total-dentro').textContent = vehiculosDentro.length;
    if (!vehiculosDentro.length) {
        tbody.innerHTML = '<tr><td colspan="7" class="vacio">No hay vehiculos dentro del parqueadero</td></tr>';
        return;
    }
    tbody.innerHTML = vehiculosDentro.map(r => `
        <tr>
            <td>${esc(r.nombre)}</td>
            <td><span class="placa">${esc(r.placa)}</span></td>
            <td>${nombreTipo(r.tipo)}</td>
            <td>${esc(r.espacio.codigo)}</td>
            <td>${fechaHora(r.horaEntrada)}</td>
            <td>${duracion(r.horaEntrada)}</td>
            <td class="text-end">${dinero.format(cobroEstimado(r))}</td>
        </tr>`).join('');
}

function pintarHistorial(lista) {
    const tbody = document.getElementById('tabla-historial');
    if (!lista.length) {
        tbody.innerHTML = '<tr><td colspan="7" class="vacio">Todavia no hay salidas registradas</td></tr>';
        return;
    }
    tbody.innerHTML = lista.map(r => `
        <tr>
            <td>${esc(r.nombre)}</td>
            <td><span class="placa">${esc(r.placa)}</span></td>
            <td>${nombreTipo(r.tipo)}</td>
            <td>${esc(r.espacio.codigo)}</td>
            <td>${fechaHora(r.horaEntrada)}</td>
            <td>${fechaHora(r.horaSalida)}</td>
            <td class="text-end">${dinero.format(Number(r.valorPagado))}</td>
        </tr>`).join('');
}

function pintarEspacios(lista) {
    document.getElementById('mapa-espacios').innerHTML = lista.map(e =>
        `<div class="espacio ${e.ocupado ? 'ocupado' : 'libre'}" title="${nombreTipo(e.tipo)}">${esc(e.codigo)}</div>`
    ).join('');
}

function pintarRecibo(r) {
    const cont = document.getElementById('recibo');
    cont.innerHTML = `
        <div class="d-flex flex-wrap justify-content-between align-items-center gap-3">
            <div>
                <h3 class="mb-2">Recibo de salida · <span class="placa">${esc(r.placa)}</span></h3>
                <dl class="row g-2 mb-0">
                    <div class="col-auto"><dt>Tipo</dt><dd>${nombreTipo(r.tipo)}</dd></div>
                    <div class="col-auto"><dt>Espacio</dt><dd>${esc(r.espacio)}</dd></div>
                    <div class="col-auto"><dt>Entrada</dt><dd>${fechaHora(r.horaEntrada)}</dd></div>
                    <div class="col-auto"><dt>Salida</dt><dd>${fechaHora(r.horaSalida)}</dd></div>
                    <div class="col-auto"><dt>Tiempo</dt><dd>${r.minutos} min</dd></div>
                    <div class="col-auto"><dt>Horas cobradas</dt><dd>${r.horasCobradas} × ${dinero.format(Number(r.tarifaHora))}</dd></div>
                </dl>
            </div>
            <div class="text-end">
                <div class="etiqueta text-muted small">TOTAL A PAGAR</div>
                <div class="total">${dinero.format(Number(r.valorPagado))}</div>
                <button class="btn btn-sm btn-outline-secondary mt-1" onclick="document.getElementById('recibo').classList.add('d-none')">Cerrar</button>
            </div>
        </div>`;
    cont.classList.remove('d-none');
}

// ---------- Carga de datos ----------

async function cargarTodo() {
    try {
        const solicitudes = [api('/vehiculos'), api('/espacios')];
        solicitudes.push(api('/resumen'), api('/historial'));
        const resultados = await Promise.all(solicitudes);
        const dentro = resultados[0];
        const espacios = resultados[1];
        vehiculosDentro = dentro;
        pintarDentro();
        pintarEspacios(espacios);
        pintarResumen(resultados[2]);
        pintarHistorial(resultados[3]);
    } catch (e) {
        alerta('No se pudo conectar con el servidor: ' + e.message, 'danger');
    }
}

// ---------- Eventos ----------

document.getElementById('form-login').addEventListener('submit', async (ev) => {
    ev.preventDefault();
    try {
        sesion = await auth('/login', { method: 'POST', body: JSON.stringify({
            usuario: document.getElementById('login-usuario').value,
            clave: document.getElementById('login-clave').value
        }) });
        sessionStorage.setItem('parqueaderoSesion', JSON.stringify(sesion));
        aplicarSesion();
        cargarTodo();
    } catch (e) { alerta(e.message, 'danger'); }
});

document.getElementById('form-registro').addEventListener('submit', async (ev) => {
    ev.preventDefault();
    try {
        sesion = await auth('/registro', { method: 'POST', body: JSON.stringify({
            usuario: document.getElementById('registro-usuario').value,
            clave: document.getElementById('registro-clave').value,
            correo: document.getElementById('registro-correo').value
        }) });
        sessionStorage.setItem('parqueaderoSesion', JSON.stringify({
            usuario: sesion.usuario,
            rol: sesion.rol
        }));
        ev.target.reset();
        aplicarSesion();
        await cargarTodo();
        alerta('Cuenta creada. Has iniciado sesion correctamente.');
    } catch (e) { alerta(e.message, 'danger'); }
});

document.getElementById('form-usuario-admin').addEventListener('submit', async (ev) => {
    ev.preventDefault();
    try {
        const resultado = await auth('/admin/usuarios', { method: 'POST', body: JSON.stringify({
            usuario: document.getElementById('admin-nuevo-usuario').value,
            correo: document.getElementById('admin-nuevo-correo').value,
            clave: document.getElementById('admin-nueva-clave').value,
            rol: document.getElementById('admin-nuevo-rol').value
        }) });
        ev.target.reset();
        alerta(`Usuario ${resultado.usuario} creado como ${resultado.rol}.`);
    } catch (e) { alerta(e.message, 'danger'); }
});

document.getElementById('ir-registro').addEventListener('click', () => mostrarAcceso(true));
document.getElementById('ir-login').addEventListener('click', () => mostrarAcceso(false));

document.getElementById('btn-cambiar-cuenta').addEventListener('click', () => {
    auth('/logout', { method: 'POST' }).catch(() => {});
    sesion = null;
    sessionStorage.removeItem('parqueaderoSesion');
    aplicarSesion();
    mostrarAcceso(false);
});

document.getElementById('btn-borrar-historial').addEventListener('click', async () => {
    if (!confirm('¿Seguro que deseas borrar todo el historial de salidas? Esta accion no se puede deshacer.')) {
        return;
    }
    try {
        await api('/historial', { method: 'DELETE' });
        alerta('Historial borrado correctamente.');
        await cargarTodo();
    } catch (e) {
        alerta(e.message, 'danger');
    }
});

document.getElementById('form-entrada').addEventListener('submit', async (ev) => {
    ev.preventDefault();
    const nombre = document.getElementById('entrada-nombre').value;
    const placa = document.getElementById('entrada-placa').value;
    const tipo = document.getElementById('entrada-tipo').value;
    try {
        const reg = await api('/entrada', { method: 'POST', body: JSON.stringify({ nombre, placa, tipo }) });
        alerta(`Entrada registrada: ${reg.placa} en el espacio ${reg.espacio.codigo}`);
        ev.target.reset();
        await cargarTodo();
    } catch (e) {
        alerta(e.message, 'danger');
    }
});

document.getElementById('form-salida').addEventListener('submit', async (ev) => {
    ev.preventDefault();
    const placa = document.getElementById('salida-placa').value.trim();
    try {
        const recibo = await api('/salida/' + encodeURIComponent(placa), { method: 'POST' });
        pintarRecibo(recibo);
        ev.target.reset();
        await cargarTodo();
    } catch (e) {
        alerta(e.message, 'danger');
    }
});

// Reloj y refresco automatico
function actualizarReloj() {
    document.getElementById('reloj').textContent =
        new Date().toLocaleString('es-CO', { dateStyle: 'full', timeStyle: 'short' });
}

actualizarReloj();
setInterval(actualizarReloj, 30000);
setInterval(pintarDentro, 30000);   // actualiza tiempos y cobro estimado
setInterval(cargarTodo, 20000); // refresca datos del servidor
aplicarSesion();
if (sesion) cargarTodo();
