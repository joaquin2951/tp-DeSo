package com.prueba.pruebatp.DAO;

import com.prueba.pruebatp.domain.ResultadoFactor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface IResultadoFactorDAO extends JpaRepository<ResultadoFactor, Integer> {

    default void guardar(ResultadoFactor resultado) { save(resultado); }

    @Query("SELECT r FROM ResultadoFactor r WHERE r.cuestionario.idCuestionario = :idCuestionario")
    List<ResultadoFactor> buscarPorCuestionario(@Param("idCuestionario") int idCuestionario);
}
