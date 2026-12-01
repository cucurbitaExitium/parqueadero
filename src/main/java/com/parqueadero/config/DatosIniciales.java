package com.parqueadero.config;

import com.parqueadero.model.Espacio;
import com.parqueadero.model.TipoVehiculo;
import com.parqueadero.repository.EspacioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

/** Crea los espacios del parqueadero la primera vez que arranca la aplicacion (si la tabla esta vacia). */
@Configuration
public class DatosIniciales {

    @Bean
    CommandLineRunner crearEspacios(EspacioRepository repo,
                                    @Value("${parqueadero.espacios.carros:20}") int carros,
                                    @Value("${parqueadero.espacios.motos:10}") int motos) {
        return args -> {
            if (repo.count() > 0) {
                return;
            }
            List<Espacio> espacios = new ArrayList<>();
            for (int i = 1; i <= carros; i++) {
                espacios.add(new Espacio(String.format("A-%02d", i), TipoVehiculo.CARRO));
            }
            for (int i = 1; i <= motos; i++) {
                espacios.add(new Espacio(String.format("M-%02d", i), TipoVehiculo.MOTO));
            }
            repo.saveAll(espacios);
        };
    }
}
