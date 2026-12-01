package com.parqueadero.dto;

import com.parqueadero.model.TipoVehiculo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Recibo que se devuelve al registrar la salida de un vehiculo. */
public record SalidaResponse(
        String placa,
        TipoVehiculo tipo,
        String espacio,
        LocalDateTime horaEntrada,
        LocalDateTime horaSalida,
        long minutos,
        long horasCobradas,
        BigDecimal tarifaHora,
        BigDecimal valorPagado) {
}
