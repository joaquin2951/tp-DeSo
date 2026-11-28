package com.prueba.pruebatp.DAO;

import com.prueba.pruebatp.domain.ConfiguracionSistema;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IConfiguracionDAO extends JpaRepository<ConfiguracionSistema, Integer> {

    Optional<ConfiguracionSistema> findFirstByOrderByIdConfiguracionAsc();

    // La configuración es una única fila, cargada en los datos iniciales
    default ConfiguracionSistema obtener() {
        return findFirstByOrderByIdConfiguracionAsc()
                .orElseThrow(() -> new IllegalStateException("No existe la configuración del sistema"));
    }
}
