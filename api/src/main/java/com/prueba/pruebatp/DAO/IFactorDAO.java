package com.prueba.pruebatp.DAO;

import com.prueba.pruebatp.domain.Factor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface IFactorDAO extends JpaRepository<Factor, Integer> {

    default void guardar(Factor factor) { save(factor); }

    default void modificar(Factor factor) { save(factor); }

    default void eliminar(int codigo) { buscarPorCodigo(codigo).ifPresent(this::delete); }

    @Query("SELECT f FROM Factor f WHERE f.codigo = :codigo")
    Optional<Factor> buscarPorCodigo(@Param("codigo") int codigo);

    @Query("""
            SELECT f FROM Factor f
            WHERE LOWER(f.competencia.nombre) LIKE LOWER(CONCAT('%', :nombreCompetencia, '%'))
              AND LOWER(f.nombre) LIKE LOWER(CONCAT('%', :nombreFactor, '%'))
            ORDER BY f.competencia.nombre, f.nroOrden
            """)
    List<Factor> buscarPorFiltros(@Param("nombreCompetencia") String nombreCompetencia,
                                  @Param("nombreFactor") String nombreFactor);

    @Query("SELECT f FROM Factor f WHERE f.competencia.codigo = :codigoCompetencia ORDER BY f.nroOrden")
    List<Factor> buscarPorCompetencia(@Param("codigoCompetencia") int codigoCompetencia);

    // Solo factores activos de competencias activas. Código 0 = no filtra. Ordenados por nombre.
    @Query("""
            SELECT f FROM Factor f
            WHERE f.estaActivo = true AND f.competencia.estaActivo = true
              AND (:codigoCompetencia = 0 OR f.competencia.codigo = :codigoCompetencia)
              AND (:codigoFactor = 0 OR f.codigo = :codigoFactor)
            ORDER BY f.nombre, f.competencia.nombre
            """)
    List<Factor> buscarActivosPorFiltros(@Param("codigoCompetencia") int codigoCompetencia,
                                         @Param("codigoFactor") int codigoFactor);

    // ¿hay otro factor activo de esa competencia con ese nombre?
    boolean existsByNombreIgnoreCaseAndEstaActivoTrueAndCompetenciaCodigoAndCodigoNot(
            String nombre, int codigoCompetencia, int codigoAExcluir);

    default boolean existeNombreActivoEnCompetencia(String nombre, int codigoCompetencia, int codigoAExcluir) {
        return existsByNombreIgnoreCaseAndEstaActivoTrueAndCompetenciaCodigoAndCodigoNot(
                nombre, codigoCompetencia, codigoAExcluir);
    }
}
