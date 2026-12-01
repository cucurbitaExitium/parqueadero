package com.parqueadero.service;

import com.parqueadero.dto.ResumenResponse;
import com.parqueadero.dto.ResumenResponse.ResumenTipo;
import com.parqueadero.dto.SalidaResponse;
import com.parqueadero.model.Espacio;
import com.parqueadero.model.Registro;
import com.parqueadero.model.TipoVehiculo;
import com.parqueadero.repository.EspacioRepository;
import com.parqueadero.repository.RegistroRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.regex.Pattern;

@Service
public class ParqueaderoService {

    // Placas colombianas: carro ABC123, moto ABC12D
    private static final Pattern PLACA_VALIDA = Pattern.compile("^[A-Z]{3}[0-9]{2}[0-9A-Z]$");

    private final EspacioRepository espacioRepo;
    private final RegistroRepository registroRepo;
    private final BigDecimal tarifaCarro;
    private final BigDecimal tarifaMoto;

    public ParqueaderoService(EspacioRepository espacioRepo,
                              RegistroRepository registroRepo,
                              @Value("${parqueadero.tarifa-hora.carro:4000}") BigDecimal tarifaCarro,
                              @Value("${parqueadero.tarifa-hora.moto:2000}") BigDecimal tarifaMoto) {
        this.espacioRepo = espacioRepo;
        this.registroRepo = registroRepo;
        this.tarifaCarro = tarifaCarro;
        this.tarifaMoto = tarifaMoto;
    }

    public Registro registrarEntrada(String nombreRecibido, String placaRecibida, TipoVehiculo tipo) {
        String nombre = normalizarNombre(nombreRecibido);
        String placa = normalizarPlaca(placaRecibida);

        if (registroRepo.findByPlacaAndHoraSalidaIsNull(placa).isPresent()) {
            throw new IllegalStateException("El vehiculo con placa " + placa + " ya se encuentra dentro del parqueadero");
        }

        Espacio espacio = espacioRepo.findByTipoAndOcupadoFalseOrderByCodigoAsc(tipo).stream()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No hay espacios disponibles para " + tipo.name().toLowerCase()));

        espacio.setOcupado(true);
        espacioRepo.save(espacio);

        Registro registro = new Registro();
        registro.setNombre(nombre);
        registro.setPlaca(placa);
        registro.setTipo(tipo);
        registro.setEspacio(espacio);
        registro.setHoraEntrada(LocalDateTime.now());
        return registroRepo.save(registro);
    }

    public SalidaResponse registrarSalida(String placaRecibida) {
        String placa = normalizarPlaca(placaRecibida);

        Registro registro = registroRepo.findByPlacaAndHoraSalidaIsNull(placa)
                .orElseThrow(() -> new NoSuchElementException("No hay ningun vehiculo con placa " + placa + " dentro del parqueadero"));

        LocalDateTime salida = LocalDateTime.now();
        long minutos = Duration.between(registro.getHoraEntrada(), salida).toMinutes();
        long horasCobradas = Math.max(1, (long) Math.ceil(minutos / 60.0)); // hora o fraccion
        BigDecimal tarifa = tarifaPara(registro.getTipo());
        BigDecimal total = tarifa.multiply(BigDecimal.valueOf(horasCobradas));

        registro.setHoraSalida(salida);
        registro.setValorPagado(total);
        registroRepo.save(registro);

        Espacio espacio = registro.getEspacio();
        espacio.setOcupado(false);
        espacioRepo.save(espacio);

        return new SalidaResponse(
                registro.getPlaca(),
                registro.getTipo(),
                espacio.getCodigo(),
                registro.getHoraEntrada(),
                salida,
                minutos,
                horasCobradas,
                tarifa,
                total);
    }

    public List<Registro> vehiculosDentro() {
        return registroRepo.findByHoraSalidaIsNullOrderByHoraEntradaDesc();
    }

    public List<Registro> historial() {
        return registroRepo.findTop50ByHoraSalidaIsNotNullOrderByHoraSalidaDesc();
    }

    public void borrarHistorial() {
        registroRepo.deleteByHoraSalidaIsNotNull();
    }

    public List<Espacio> espacios() {
        return espacioRepo.findAllByOrderByCodigoAsc();
    }

    public ResumenResponse resumen() {
        List<ResumenTipo> tipos = Arrays.stream(TipoVehiculo.values())
                .map(t -> {
                    long total = espacioRepo.countByTipo(t);
                    long ocupados = espacioRepo.countByTipoAndOcupadoTrue(t);
                    return new ResumenTipo(t, total, ocupados, total - ocupados, tarifaPara(t));
                })
                .toList();

        BigDecimal ingresosHoy = registroRepo.sumarIngresosDesde(LocalDate.now().atStartOfDay());
        return new ResumenResponse(tipos, ingresosHoy != null ? ingresosHoy : BigDecimal.ZERO);
    }

    private BigDecimal tarifaPara(TipoVehiculo tipo) {
        return tipo == TipoVehiculo.CARRO ? tarifaCarro : tarifaMoto;
    }

    private String normalizarPlaca(String placa) {
        String limpia = placa == null ? "" : placa.trim().toUpperCase().replace("-", "").replace(" ", "");
        if (!PLACA_VALIDA.matcher(limpia).matches()) {
            throw new IllegalArgumentException("Placa invalida. Formato esperado: ABC123 (carro) o ABC12D (moto)");
        }
        return limpia;
    }

    private String normalizarNombre(String nombre) {
        String limpio = nombre == null ? "" : nombre.trim().replaceAll("\\s+", " ");
        if (limpio.isBlank() || limpio.length() > 100) {
            throw new IllegalArgumentException("El nombre es obligatorio y no puede superar 100 caracteres");
        }
        return limpio;
    }
}
