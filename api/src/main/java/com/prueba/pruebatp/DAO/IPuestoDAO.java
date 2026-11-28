package com.prueba.pruebatp.DAO;

import com.prueba.pruebatp.domain.Puesto;
import com.prueba.pruebatp.enums.EstadoCuestionario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface IPuestoDAO extends JpaRepository<Puesto, Integer> {

    default void guardar(Puesto puesto) { save(puesto); }

    default void modificar(Puesto puesto) { save(puesto); }

    default void eliminar(int codigo) { buscarPorCodigo(codigo).ifPresent(this::delete); }

    @Query("SELECT p FROM Puesto p WHERE p.codigo = :codigo")
    Optional<Puesto> buscarPorCodigo(@Param("codigo") int codigo);

    // Los filtros vacíos no filtran. Los textos se buscan por coincidencia parcial, sin distinguir mayúsculas.
    @Query("""
            SELECT p FROM Puesto p
            WHERE (:codigo = '' OR CAST(p.codigo AS string) LIKE CONCAT('%', :codigo, '%'))
              AND LOWER(p.nombre) LIKE LOWER(CONCAT('%', :nombre, '%'))
              AND LOWER(p.nombreEmpresa) LIKE LOWER(CONCAT('%', :empresa, '%'))
            ORDER BY p.nombre
            """)
    List<Puesto> buscarPorFiltros(@Param("codigo") String codigo,
                                  @Param("nombre") String nombre,
                                  @Param("empresa") String empresa);

    // empresas de los puestos activos
    @Query("SELECT DISTINCT p.nombreEmpresa FROM Puesto p WHERE p.estaActivo = true ORDER BY p.nombreEmpresa")
    List<String> buscarEmpresasActivas();

    //¿hay otro puesto activo con ese nombre en esa empresa?
    boolean existsByNombreIgnoreCaseAndNombreEmpresaIgnoreCaseAndEstaActivoTrueAndCodigoNot(
            String nombre, String nombreEmpresa, int codigoAExcluir);

    default boolean existeNombreActivoEnEmpresa(String nombre, String empresa, int codigoAExcluir) {
        return existsByNombreIgnoreCaseAndNombreEmpresaIgnoreCaseAndEstaActivoTrueAndCodigoNot(
                nombre, empresa, codigoAExcluir);
    }

    //cuestionarios del puesto (en cualquiera de sus evaluaciones) que están en alguno de esos estados
    @Query("""
            SELECT COUNT(c) FROM Cuestionario c
            WHERE c.evaluacion.puesto.codigo = :codigo AND c.estado IN :estados
            """)
    long contarCuestionariosEnEstados(@Param("codigo") int codigo,
                                      @Param("estados") Collection<EstadoCuestionario> estados);

    //un puesto está en uso si tiene evaluaciones asociadas
    @Query("SELECT COUNT(e) FROM Evaluacion e WHERE e.puesto.codigo = :codigo")
    long contarEvaluaciones(@Param("codigo") int codigo);

    //todos los cuestionarios generados para el puesto, en cualquier estado
    default long contarCuestionarios(int codigo) {
        return contarCuestionariosEnEstados(codigo, List.of(EstadoCuestionario.values()));
    }

    //candidatos que todavía pueden contestar (ACTIVO) o están contestando (EN_PROCESO)
    default long contarCuestionariosPendientes(int codigo) {
        return contarCuestionariosEnEstados(codigo,
                List.of(EstadoCuestionario.ACTIVO, EstadoCuestionario.EN_PROCESO));
    }
}
