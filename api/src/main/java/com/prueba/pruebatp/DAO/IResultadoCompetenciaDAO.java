package com.prueba.pruebatp.DAO;

import com.prueba.pruebatp.domain.ResultadoCompetencia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface IResultadoCompetenciaDAO extends JpaRepository<ResultadoCompetencia, Integer> {

    default void guardar(ResultadoCompetencia resultado) { save(resultado); }

    @Query("SELECT r FROM ResultadoCompetencia r WHERE r.cuestionario.idCuestionario = :idCuestionario")
    List<ResultadoCompetencia> buscarPorCuestionario(@Param("idCuestionario") int idCuestionario);
}
