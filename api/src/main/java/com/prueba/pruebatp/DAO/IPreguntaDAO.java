package com.prueba.pruebatp.DAO;

import com.prueba.pruebatp.domain.Pregunta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * La baja de una pregunta es lógica (estaActiva = false) para no romper los cuestionarios ya armados.
 * Por eso las búsquedas y las validaciones de duplicado consideran solo las preguntas activas.
 */
public interface IPreguntaDAO extends JpaRepository<Pregunta, Integer> {

    default void guardar(Pregunta pregunta) { save(pregunta); }

    default void modificar(Pregunta pregunta) { save(pregunta); }

    default void eliminar(int idPregunta) { deleteById(idPregunta); }

    boolean existsByNombreIgnoreCaseAndFactorCodigoAndEstaActivaTrue(String nombre, int codigoFactor);

    boolean existsByPreguntaIgnoreCaseAndFactorCodigoAndEstaActivaTrue(String pregunta, int codigoFactor);

    boolean existsByNombreIgnoreCaseAndFactorCodigoAndEstaActivaTrueAndIdPreguntaNot(
            String nombre, int codigoFactor, int idPregunta);

    boolean existsByPreguntaIgnoreCaseAndFactorCodigoAndEstaActivaTrueAndIdPreguntaNot(
            String pregunta, int codigoFactor, int idPregunta);

    default boolean existeOtraPorNombreEnFactor(String nombre, int codigoFactor, int idPregunta) {
        return existsByNombreIgnoreCaseAndFactorCodigoAndEstaActivaTrueAndIdPreguntaNot(nombre, codigoFactor, idPregunta);
    }

    default boolean existeOtraPorPreguntaEnFactor(String pregunta, int codigoFactor, int idPregunta) {
        return existsByPreguntaIgnoreCaseAndFactorCodigoAndEstaActivaTrueAndIdPreguntaNot(pregunta, codigoFactor, idPregunta);
    }

    default boolean existePorNombreEnFactor(String nombre, int codigoFactor) {
        return existsByNombreIgnoreCaseAndFactorCodigoAndEstaActivaTrue(nombre, codigoFactor);
    }

    default boolean existePorPreguntaEnFactor(String pregunta, int codigoFactor) {
        return existsByPreguntaIgnoreCaseAndFactorCodigoAndEstaActivaTrue(pregunta, codigoFactor);
    }

    //codigoCompetencia y codigoFactor pueden ser null (no filtran); nombre "" no filtra.
    @Query("""
            SELECT p FROM Pregunta p
            WHERE p.estaActiva = true
              AND (CAST(:codigoCompetencia AS integer) IS NULL OR p.factor.competencia.codigo = :codigoCompetencia)
              AND (CAST(:codigoFactor AS integer) IS NULL OR p.factor.codigo = :codigoFactor)
              AND LOWER(p.nombre) LIKE LOWER(CONCAT('%', :nombre, '%'))
            ORDER BY p.factor.competencia.nombre, p.factor.nroOrden, p.nombre
            """)
    List<Pregunta> buscarPorFiltros(@Param("codigoCompetencia") Integer codigoCompetencia,
                                    @Param("codigoFactor") Integer codigoFactor,
                                    @Param("nombre") String nombre);

    // Solo preguntas activas: son las que pueden entrar en un cuestionario
    @Query("SELECT p FROM Pregunta p WHERE p.factor.codigo = :codigoFactor AND p.estaActiva = true ORDER BY p.idPregunta")
    List<Pregunta> buscarPorFactor(@Param("codigoFactor") int codigoFactor);
}
