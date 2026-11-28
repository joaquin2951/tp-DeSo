package com.prueba.pruebatp.DAO;

import com.prueba.pruebatp.domain.Evaluacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface IEvaluacionDAO extends JpaRepository<Evaluacion, Integer> {

    default void guardar(Evaluacion evaluacion) { save(evaluacion); }

    @Query("SELECT e FROM Evaluacion e WHERE e.puesto.codigo = :codigoPuesto ORDER BY e.nroEvaluacion")
    List<Evaluacion> buscarPorPuesto(@Param("codigoPuesto") int codigoPuesto);
}
