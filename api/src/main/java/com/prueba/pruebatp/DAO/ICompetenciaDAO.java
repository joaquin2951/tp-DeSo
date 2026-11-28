package com.prueba.pruebatp.DAO;

import com.prueba.pruebatp.domain.Competencia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ICompetenciaDAO extends JpaRepository<Competencia, Integer> {

    default void guardar(Competencia competencia) { save(competencia); }

    default void modificar(Competencia competencia) { save(competencia); }

    default void eliminar(int codigo) { buscarPorCodigo(codigo).ifPresent(this::delete); }

    @Query("SELECT c FROM Competencia c WHERE c.codigo = :codigo")
    Optional<Competencia> buscarPorCodigo(@Param("codigo") int codigo);

    // nombre "" devuelve todas
    @Query("SELECT c FROM Competencia c WHERE LOWER(c.nombre) LIKE LOWER(CONCAT('%', :nombre, '%')) ORDER BY c.nombre")
    List<Competencia> buscarPorNombre(@Param("nombre") String nombre);

    //¿hay otra competencia activa con ese nombre?
    boolean existsByNombreIgnoreCaseAndEstaActivoTrueAndCodigoNot(String nombre, int codigo);

    default boolean existeNombreActivo(String nombre, int codigoAExcluir) {
        return existsByNombreIgnoreCaseAndEstaActivoTrueAndCodigoNot(nombre, codigoAExcluir);
    }

    //cantidad de puestos activos que piden esta competencia
    @Query("SELECT COUNT(pc) FROM PuestoCompetencia pc WHERE pc.competencia.codigo = :codigo AND pc.puesto.estaActivo = true")
    long contarPuestosActivosQueLaRequieren(@Param("codigo") int codigo);

    @Query("SELECT COUNT(f) FROM Factor f WHERE f.competencia.codigo = :codigo AND f.estaActivo = true")
    long contarFactoresActivos(@Param("codigo") int codigo);
}
