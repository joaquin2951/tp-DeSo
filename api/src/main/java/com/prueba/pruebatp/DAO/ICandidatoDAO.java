package com.prueba.pruebatp.DAO;

import com.prueba.pruebatp.domain.Candidato;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ICandidatoDAO extends JpaRepository<Candidato, Integer> {

    default void guardar(Candidato candidato) { save(candidato); }

    default void modificar(Candidato candidato) { save(candidato); }

    default void eliminar(int legajo) { buscarPorLegajo(legajo).ifPresent(this::delete); }

    @Query("SELECT c FROM Candidato c WHERE c.legajoCandidato = :legajo")
    Optional<Candidato> buscarPorLegajo(@Param("legajo") int legajo);

    // Los filtros vacíos ("") no filtran
    @Query("""
            SELECT c FROM Candidato c
            WHERE LOWER(c.usuario.nombre) LIKE LOWER(CONCAT('%', :nombre, '%'))
              AND LOWER(c.usuario.apellido) LIKE LOWER(CONCAT('%', :apellido, '%'))
              AND (:nroCandidato = '' OR CAST(c.legajoCandidato AS string) LIKE CONCAT('%', :nroCandidato, '%'))
            ORDER BY c.usuario.apellido, c.usuario.nombre
            """)
    List<Candidato> buscarPorFiltros(@Param("nombre") String nombre,
                                     @Param("apellido") String apellido,
                                     @Param("nroCandidato") String nroCandidato);

    @Query("SELECT c FROM Candidato c WHERE c.usuario.tipoDocumento = :tipoDoc AND c.usuario.nroDocumento = :nroDoc")
    Optional<Candidato> buscarPorDocumento(@Param("tipoDoc") String tipoDoc, @Param("nroDoc") String nroDoc);
}
