package com.parqueadero.config;

import com.parqueadero.model.Cuenta;
import com.parqueadero.model.Rol;
import com.parqueadero.repository.CuentaRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CuentasIniciales {

    @Bean
    CommandLineRunner crearAdministrador(
            CuentaRepository cuentas,
            @Value("${spring.security.user.name:admin}") String usuario,
            @Value("${spring.security.user.password:1234567}") String clave,
            @Value("${parqueadero.admin.correo:admin@gmail.com}") String correo) {
        return args -> {
            if (!cuentas.existsByUsuario(usuario)) {
                cuentas.save(new Cuenta(usuario, clave, correo, Rol.ADMIN));
            }
        };
    }
}
