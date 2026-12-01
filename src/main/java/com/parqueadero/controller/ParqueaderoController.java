package com.parqueadero.controller;

import com.parqueadero.dto.EntradaRequest;
import com.parqueadero.dto.ResumenResponse;
import com.parqueadero.dto.SalidaResponse;
import com.parqueadero.model.Espacio;
import com.parqueadero.model.Registro;
import com.parqueadero.service.ParqueaderoService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/parqueadero")
public class ParqueaderoController {

    private final ParqueaderoService service;

    public ParqueaderoController(ParqueaderoService service) {
        this.service = service;
    }

    @PostMapping("/entrada")
    public ResponseEntity<Registro> entrada(@Valid @RequestBody EntradaRequest request, HttpSession session) {
        exigirAdministrador(session);
        Registro registro = service.registrarEntrada(request.nombre(), request.placa(), request.tipo());
        return ResponseEntity.status(HttpStatus.CREATED).body(registro);
    }

    @PostMapping("/salida/{placa}")
    public SalidaResponse salida(@PathVariable String placa, HttpSession session) {
        exigirAdministrador(session);
        return service.registrarSalida(placa);
    }

    @GetMapping("/vehiculos")
    public List<Registro> vehiculosDentro() {
        return service.vehiculosDentro();
    }

    @GetMapping("/historial")
    public List<Registro> historial() {
        return service.historial();
    }

    @DeleteMapping("/historial")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void borrarHistorial(HttpSession session) {
        exigirAdministrador(session);
        service.borrarHistorial();
    }

    @GetMapping("/espacios")
    public List<Espacio> espacios() {
        return service.espacios();
    }

    @GetMapping("/resumen")
    public ResumenResponse resumen() {
        return service.resumen();
    }

    private void exigirAdministrador(HttpSession session) {
        if (!"ADMIN".equals(session.getAttribute("rol"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Solo un administrador puede realizar esta operacion");
        }
    }
}
