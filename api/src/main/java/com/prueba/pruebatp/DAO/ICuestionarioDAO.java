package com.prueba.pruebatp.DAO;

import com.prueba.pruebatp.domain.Cuestionario;
import com.prueba.pruebatp.enums.EstadoCuestionario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ICuestionarioDAO extends JpaRepository<Cuestionario, Integer> {

    default void guardar(Cuestionario cuestionario) { save(cuestionario); }

    default void modificar(Cuestionario cuestionario) { save(cuestionario); }

    boolean existsByClaveAcceso(String claveAcceso);

    default Optional<Cuestionario> buscarPorId(int idCuestionario) { return findById(idCuestionario); }

    @Query("""
            SELECT c FROM Cuestionario c
            WHERE c.candidato.legajoCandidato = :legajo AND c.estado IN :estados
            ORDER BY c.idCuestionario DESC
            """)
    List<Cuestionario> buscarPorCandidatoYEstados(@Param("legajo") int legajo,
                                                  @Param("estados") Collection<EstadoCuestionario> estados);

    // El cuestionario ACTIVO o EN_PROCESO del candidato (el más reciente)
    default Optional<Cuestionario> buscarActivoPorCandidato(int legajo) {
        return buscarPorCandidatoYEstados(legajo, List.of(EstadoCuestionario.ACTIVO, EstadoCuestionario.EN_PROCESO))
                .stream().findFirst();
    }

    List<Cuestionario> findByEstado(EstadoCuestionario estado);

    // EN_PROCESO cuyo tiempo maximo ya se supero
    default List<Cuestionario> buscarVencidos() {
        java.time.LocalDateTime ahora = java.time.LocalDateTime.now();
        return findByEstado(EstadoCuestionario.EN_PROCESO).stream()
                .filter(c -> c.getFechaHoraInicio() != null
                        && c.getFechaHoraInicio().plusMinutes(c.getTiempoMaximoMinutos()).isBefore(ahora))
                .toList();
    }

    // ACTIVO sin iniciar: devuelve todos los ACTIVO; el gestor aplica el límite tiempoMaximoActivoHoras
    // de la configuración
    default List<Cuestionario> buscarSinContestar() {
        return findByEstado(EstadoCuestionario.ACTIVO);
    }

    @Query("SELECT c FROM Cuestionario c WHERE c.evaluacion.idEvaluacion = :idEvaluacion ORDER BY c.idCuestionario")
    List<Cuestionario> buscarPorEvaluacion(@Param("idEvaluacion") int idEvaluacion);
}
