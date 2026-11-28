package com.prueba.pruebatp.DAO;

import com.prueba.pruebatp.domain.RespuestaCandidato;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface IRespuestaCandidatoDAO extends JpaRepository<RespuestaCandidato, Integer> {

    default void guardar(RespuestaCandidato respuesta) { save(respuesta); }

    @Query("""
            SELECT r FROM RespuestaCandidato r
            WHERE r.bloquePregunta.bloqueCuestionario.cuestionario.idCuestionario = :idCuestionario
            """)
    List<RespuestaCandidato> buscarPorCuestionario(@Param("idCuestionario") int idCuestionario);
}
