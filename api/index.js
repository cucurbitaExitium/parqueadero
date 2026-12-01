const admin = require('firebase-admin');
const crypto = require('crypto');

let db;

function initFirebase() {
  if (db) return db;

  let credential;
  if (process.env.FIREBASE_CREDENTIALS_JSON) {
    const serviceAccount = JSON.parse(process.env.FIREBASE_CREDENTIALS_JSON);
    credential = admin.credential.cert(serviceAccount);
  } else if (process.env.FIREBASE_PROJECT_ID && process.env.FIREBASE_CLIENT_EMAIL && process.env.FIREBASE_PRIVATE_KEY) {
    credential = admin.credential.cert({
      projectId: process.env.FIREBASE_PROJECT_ID,
      clientEmail: process.env.FIREBASE_CLIENT_EMAIL,
      privateKey: process.env.FIREBASE_PRIVATE_KEY.replace(/\\n/g, '\n')
    });
  } else {
    throw new Error('Configura las credenciales de Firebase en las variables de entorno de Vercel');
  }

  if (!admin.apps.length) admin.initializeApp({ credential });
  db = admin.firestore();
  return db;
}

function json(res, status, body) {
  res.status(status).setHeader('Content-Type', 'application/json');
  res.end(JSON.stringify(body));
}

function readJson(req) {
  return req.body && typeof req.body === 'object' ? req.body : {};
}

function sign(value) {
  const secret = process.env.SESSION_SECRET || 'cambiar-este-secreto-en-vercel';
  return crypto.createHmac('sha256', secret).update(value).digest('base64url');
}

function makeCookie(req, session) {
  const value = Buffer.from(JSON.stringify(session)).toString('base64url');
  return `${value}.${sign(value)}`;
}

function readSession(req) {
  const cookies = (req.headers.cookie || '').split(';').map(v => v.trim());
  const cookie = cookies.find(v => v.startsWith('parqueadero_session='));
  if (!cookie) return null;
  const value = cookie.split('=', 2)[1];
  const dot = value.lastIndexOf('.');
  if (dot < 0) return null;
  const payload = value.slice(0, dot);
  const signature = value.slice(dot + 1);
  if (sign(payload) !== signature) return null;
  try { return JSON.parse(Buffer.from(payload, 'base64url').toString('utf8')); }
  catch (_) { return null; }
}

function requireAdmin(req) {
  const session = readSession(req);
  if (!session || session.rol !== 'ADMIN') {
    const error = new Error('Solo un administrador puede realizar esta operación');
    error.status = 403;
    throw error;
  }
  return session;
}

function normalizarPlaca(placa) {
  const limpia = String(placa || '').trim().toUpperCase().replace(/[-\s]/g, '');
  if (!/^[A-Z]{3}[0-9]{2}[0-9A-Z]$/.test(limpia)) {
    throw Object.assign(new Error('Placa inválida. Formato esperado: ABC123 (carro) o ABC12D (moto)'), { status: 400 });
  }
  return limpia;
}

function nombreTipo(tipo) { return tipo === 'CARRO' ? 'Carro' : 'Moto'; }

async function asegurarDatos(db) {
  const espacios = await db.collection('espacios').limit(1).get();
  if (espacios.empty) {
    const batch = db.batch();
    for (let i = 1; i <= 20; i++) {
      const codigo = `A-${String(i).padStart(2, '0')}`;
      batch.set(db.collection('espacios').doc(codigo), { codigo, tipo: 'CARRO', ocupado: false });
    }
    for (let i = 1; i <= 10; i++) {
      const codigo = `M-${String(i).padStart(2, '0')}`;
      batch.set(db.collection('espacios').doc(codigo), { codigo, tipo: 'MOTO', ocupado: false });
    }
    await batch.commit();
  }

  const adminDoc = await db.collection('cuentas').doc('admin').get();
  if (!adminDoc.exists) {
    await db.collection('cuentas').doc('admin').set({
      usuario: 'admin',
      clave: process.env.ADMIN_PASSWORD || '1234567',
      correo: process.env.ADMIN_EMAIL || 'admin@gmail.com',
      rol: 'ADMIN'
    });
  }
}

async function auth(db, req, res, action) {
  if (action === 'login') {
    const body = readJson(req);
    const usuario = String(body.usuario || '').trim().toLowerCase();
    const snapshot = await db.collection('cuentas').where('usuario', '==', usuario).limit(1).get();
    const doc = snapshot.docs[0];
    if (!doc || doc.get('clave') !== String(body.clave || '')) {
      return json(res, 401, { mensaje: 'Usuario o clave incorrectos' });
    }
    const cuenta = doc.data();
    const session = { usuario: cuenta.usuario, rol: cuenta.rol };
    res.setHeader('Set-Cookie', `parqueadero_session=${makeCookie(req, session)}; HttpOnly; Path=/; SameSite=Lax; Max-Age=28800${process.env.NODE_ENV === 'production' ? '; Secure' : ''}`);
    return json(res, 200, session);
  }

  if (action === 'logout') {
    res.setHeader('Set-Cookie', 'parqueadero_session=; HttpOnly; Path=/; Max-Age=0; SameSite=Lax');
    return json(res, 200, { mensaje: 'Sesión cerrada' });
  }

  if (action === 'registro' || action === 'admin/usuarios') {
    if (action === 'admin/usuarios') requireAdmin(req);
    const body = readJson(req);
    const usuario = String(body.usuario || '').trim().toLowerCase();
    const clave = String(body.clave || '');
    const correo = String(body.correo || '').trim().toLowerCase();
    if (usuario.length < 3 || clave.length < 6 || !correo) {
      return json(res, 400, { mensaje: 'Datos de usuario inválidos' });
    }
    const existente = await db.collection('cuentas').where('usuario', '==', usuario).limit(1).get();
    if (!existente.empty) return json(res, 409, { mensaje: 'El usuario ya está registrado' });
    const rol = action === 'registro' ? 'CLIENTE' : (body.rol === 'ADMIN' ? 'ADMIN' : 'CLIENTE');
    await db.collection('cuentas').doc(usuario).set({ usuario, clave, correo, rol });

    if (action === 'registro') {
      const session = { usuario, rol };
      res.setHeader('Set-Cookie', `parqueadero_session=${makeCookie(req, session)}; HttpOnly; Path=/; SameSite=Lax; Max-Age=28800${process.env.NODE_ENV === 'production' ? '; Secure' : ''}`);
    }
    return json(res, action === 'registro' ? 201 : 201, { mensaje: 'Usuario creado correctamente', usuario, rol });
  }

  return json(res, 404, { mensaje: 'Ruta de autenticación no encontrada' });
}

async function parqueadero(db, req, res, parts) {
  if (parts[0] === 'vehiculos' && req.method === 'GET') {
    const snapshot = await db.collection('registros').where('horaSalida', '==', null).get();
    const resultado = snapshot.docs.map(doc => ({ id: doc.id, ...doc.data() })).sort((a, b) => String(b.horaEntrada).localeCompare(String(a.horaEntrada)));
    return json(res, 200, resultado);
  }

  if (parts[0] === 'espacios' && req.method === 'GET') {
    const snapshot = await db.collection('espacios').orderBy('codigo').get();
    return json(res, 200, snapshot.docs.map(doc => ({ id: doc.id, ...doc.data() })));
  }

  if (parts[0] === 'historial' && req.method === 'GET') {
    const snapshot = await db.collection('registros').get();
    const resultado = snapshot.docs.map(doc => ({ id: doc.id, ...doc.data() }))
      .filter(r => r.horaSalida)
      .sort((a, b) => String(b.horaSalida).localeCompare(String(a.horaSalida)))
      .slice(0, 50);
    return json(res, 200, resultado);
  }

  if (parts[0] === 'historial' && req.method === 'DELETE') {
    requireAdmin(req);
    const snapshot = await db.collection('registros').get();
    const batch = db.batch();
    let count = 0;
    snapshot.docs.forEach(doc => { if (doc.data().horaSalida) { batch.delete(doc.ref); count++; } });
    if (count) await batch.commit();
    res.status(204).end();
    return;
  }

  if (parts[0] === 'resumen' && req.method === 'GET') {
    const [espacios, registros] = await Promise.all([
      db.collection('espacios').get(),
      db.collection('registros').get()
    ]);
    const tarifas = { CARRO: Number(process.env.PARQUEADERO_TARIFA_CARRO || 4000), MOTO: Number(process.env.PARQUEADERO_TARIFA_MOTO || 2000) };
    const tipos = ['CARRO', 'MOTO'].map(tipo => {
      const lista = espacios.docs.map(doc => doc.data()).filter(e => e.tipo === tipo);
      const ocupados = lista.filter(e => e.ocupado).length;
      return { tipo, total: lista.length, ocupados, disponibles: lista.length - ocupados, tarifaHora: tarifas[tipo] };
    });
    const hoy = new Date();
    hoy.setHours(0, 0, 0, 0);
    let ingresosHoy = 0;
    registros.docs.forEach(doc => {
      const r = doc.data();
      if (r.horaSalida && new Date(r.horaSalida) >= hoy) ingresosHoy += Number(r.valorPagado || 0);
    });
    return json(res, 200, { tipos, ingresosHoy });
  }

  if (parts[0] === 'entrada' && req.method === 'POST') {
    requireAdmin(req);
    const body = readJson(req);
    const nombre = String(body.nombre || '').trim().replace(/\s+/g, ' ');
    if (!nombre || nombre.length > 100) throw Object.assign(new Error('El nombre es obligatorio y no puede superar 100 caracteres'), { status: 400 });
    const placa = normalizarPlaca(body.placa);
    const tipo = body.tipo === 'MOTO' ? 'MOTO' : 'CARRO';

    const activos = await db.collection('registros').where('placa', '==', placa).where('horaSalida', '==', null).limit(1).get();
    if (!activos.empty) throw Object.assign(new Error(`El vehículo con placa ${placa} ya se encuentra dentro del parqueadero`), { status: 409 });

    const libres = await db.collection('espacios').where('tipo', '==', tipo).where('ocupado', '==', false).orderBy('codigo').limit(1).get();
    if (libres.empty) throw Object.assign(new Error(`No hay espacios disponibles para ${tipo.toLowerCase()}`), { status: 409 });

    const espacioDoc = libres.docs[0];
    const espacio = { id: espacioDoc.id, ...espacioDoc.data() };
    await espacioDoc.ref.update({ ocupado: true });

    const horaEntrada = new Date().toISOString();
    const registro = { nombre, placa, tipo, espacio, horaEntrada, horaSalida: null, valorPagado: null };
    const registroRef = await db.collection('registros').add(registro);
    return json(res, 201, { id: registroRef.id, ...registro });
  }

  if (parts[0] === 'salida' && req.method === 'POST') {
    requireAdmin(req);
    const placa = normalizarPlaca(parts[1]);
    const activos = await db.collection('registros').where('placa', '==', placa).where('horaSalida', '==', null).limit(1).get();
    if (activos.empty) throw Object.assign(new Error(`No hay ningún vehículo con placa ${placa} dentro del parqueadero`), { status: 404 });

    const doc = activos.docs[0];
    const registro = doc.data();
    const salida = new Date();
    const entrada = new Date(registro.horaEntrada);
    const minutos = Math.max(0, Math.floor((salida - entrada) / 60000));
    const horasCobradas = Math.max(1, Math.ceil(minutos / 60));
    const tarifaHora = tipoTarifa(registro.tipo);
    const valorPagado = horasCobradas * tarifaHora;

    await doc.ref.update({ horaSalida: salida.toISOString(), valorPagado });
    if (registro.espacio && registro.espacio.id) {
      await db.collection('espacios').doc(registro.espacio.id).update({ ocupado: false });
    } else if (registro.espacio && registro.espacio.codigo) {
      await db.collection('espacios').doc(registro.espacio.codigo).update({ ocupado: false });
    }

    return json(res, 200, {
      placa,
      tipo: registro.tipo,
      espacio: registro.espacio.codigo,
      horaEntrada: registro.horaEntrada,
      horaSalida: salida.toISOString(),
      minutos,
      horasCobradas,
      tarifaHora,
      valorPagado
    });
  }

  return json(res, 404, { mensaje: 'Ruta no encontrada' });
}

function tipoTarifa(tipo) {
  return tipo === 'CARRO'
    ? Number(process.env.PARQUEADERO_TARIFA_CARRO || 4000)
    : Number(process.env.PARQUEADERO_TARIFA_MOTO || 2000);
}

module.exports = async function handler(req, res) {
  try {
    const db = initFirebase();
    await asegurarDatos(db);
    const ruta = String(req.url || '').split('?')[0].replace(/^\/api\/?/, '').replace(/\/+$/, '') ||
      String((req.query && req.query.path) || '').replace(/^\/+/, '').replace(/\/+$/, '');
    const parts = ruta.split('/').filter(Boolean);

    if (parts[0] === 'auth') {
      return await auth(db, req, res, parts.slice(1).join('/'));
    }
    if (parts[0] === 'parqueadero') {
      return await parqueadero(db, req, res, parts.slice(1));
    }
    return json(res, 404, { mensaje: 'Ruta no encontrada' });
  } catch (error) {
    console.error(error);
    return json(res, error.status || 500, { mensaje: error.message || 'Error interno del servidor' });
  }
};
