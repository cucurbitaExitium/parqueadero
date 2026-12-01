package com.parqueadero.dto;

import com.parqueadero.model.TipoVehiculo;

import java.math.BigDecimal;
import java.util.List;

public record ResumenResponse(List<ResumenTipo> tipos, BigDecimal ingresosHoy) {

    public record ResumenTipo(
            TipoVehiculo tipo,
            long total,
            long ocupados,
            long disponibles,
            BigDecimal tarifaHora) {
    }
}
