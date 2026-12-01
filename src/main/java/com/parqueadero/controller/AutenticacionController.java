package com.parqueadero.controller;

import com.parqueadero.dto.CrearUsuarioRequest;
import com.parqueadero.dto.LoginRequest;
import com.parqueadero.dto.RegistroCuentaRequest;
import com.parqueadero.model.Cuenta;
import com.parqueadero.model.Rol;
import com.parqueadero.repository.CuentaRepository;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AutenticacionController {

    private final CuentaRepository cuentas;

    public AutenticacionController(CuentaRepository cuentas) {
        this.cuentas = cuentas;
    }

    @PostMapping("/login")
    public Map<String, String> login(@Valid @RequestBody LoginRequest request, HttpSession session) {
        Cuenta cuenta = cuentas.findByUsuario(request.usuario().trim().toLowerCase())
            .filter(encontrada -> encontrada.getClave().equals(request.clave()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario o clave incorrectos"));
        session.setAttribute("rol", cuenta.getRol().name());
        session.setAttribute("usuario", cuenta.getUsuario());
        return Map.of("usuario", cuenta.getUsuario(), "rol", cuenta.getRol().name());
    }

    @PostMapping("/logout")
    public void logout(HttpSession session) {
        session.invalidate();
    }

    @PostMapping("/registro")
    public ResponseEntity<Map<String, String>> registrar(
            @Valid @RequestBody RegistroCuentaRequest request, HttpSession session) {
        ResponseEntity<Map<String, String>> respuesta =
                crear(request.usuario(), request.clave(), request.correo(), Rol.CLIENTE);
        session.setAttribute("rol", Rol.CLIENTE.name());
        session.setAttribute("usuario", request.usuario().trim().toLowerCase());
        return respuesta;
    }

    @PostMapping("/admin/usuarios")
    public ResponseEntity<Map<String, String>> crearDesdeAdministracion(
            @Valid @RequestBody CrearUsuarioRequest request, HttpSession session) {
        exigirAdministrador(session);
        return crear(request.usuario(), request.clave(), request.correo(), request.rol());
    }

    private void exigirAdministrador(HttpSession session) {
        if (!Rol.ADMIN.name().equals(session.getAttribute("rol"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Solo un administrador puede realizar esta operacion");
        }
    }

    private ResponseEntity<Map<String, String>> crear(
            String nombre, String clave, String correo, Rol rol) {
        String usuario = nombre.trim().toLowerCase();
        if (cuentas.existsByUsuario(usuario)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El usuario ya esta registrado");
        }
        cuentas.save(new Cuenta(usuario, clave, correo.trim().toLowerCase(), rol));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("mensaje", "Usuario creado correctamente", "usuario", usuario, "rol", rol.name()));
    }
}
