package com.prueba.pruebatp.DAO;

import com.prueba.pruebatp.domain.BloqueCuestionario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface IBloqueCuestionarioDAO extends JpaRepository<BloqueCuestionario, Integer> {

    default void guardar(BloqueCuestionario bloque) { save(bloque); }

    default void modificar(BloqueCuestionario bloque) { save(bloque); }

    @Query("SELECT b FROM BloqueCuestionario b WHERE b.cuestionario.idCuestionario = :idCuestionario ORDER BY b.numeroBloque")
    List<BloqueCuestionario> buscarPorCuestionario(@Param("idCuestionario") int idCuestionario);
}
