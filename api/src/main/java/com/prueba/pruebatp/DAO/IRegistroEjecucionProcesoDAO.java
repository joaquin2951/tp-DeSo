package com.prueba.pruebatp.DAO;

import com.prueba.pruebatp.domain.RegistroEjecucionProceso;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IRegistroEjecucionProcesoDAO extends JpaRepository<RegistroEjecucionProceso, Integer> {

    default void guardar(RegistroEjecucionProceso registro) { save(registro); }
}
