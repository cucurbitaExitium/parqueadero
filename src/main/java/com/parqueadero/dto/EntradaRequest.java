package com.parqueadero.dto;

import com.parqueadero.model.TipoVehiculo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record EntradaRequest(
        @NotBlank(message = "El nombre es obligatorio") String nombre,
        @NotBlank(message = "La placa es obligatoria") String placa,
        @NotNull(message = "El tipo de vehiculo es obligatorio") TipoVehiculo tipo) {
}
