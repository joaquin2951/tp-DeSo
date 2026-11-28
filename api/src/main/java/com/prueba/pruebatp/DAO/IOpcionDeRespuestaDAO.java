package com.prueba.pruebatp.DAO;

import com.prueba.pruebatp.domain.OpcionDeRespuesta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface IOpcionDeRespuestaDAO extends JpaRepository<OpcionDeRespuesta, Integer> {

    default void guardar(OpcionDeRespuesta opcionDeRespuesta) { save(opcionDeRespuesta); }

    default void modificar(OpcionDeRespuesta opcionDeRespuesta) { save(opcionDeRespuesta); }

    default void eliminar(int idOpcionDeRespuesta) { deleteById(idOpcionDeRespuesta); }

    default Optional<OpcionDeRespuesta> buscarPorId(int idOpcionDeRespuesta) { return findById(idOpcionDeRespuesta); }

    // nombre "" devuelve todas
    @Query("SELECT o FROM OpcionDeRespuesta o WHERE LOWER(o.nombre) LIKE LOWER(CONCAT('%', :nombre, '%')) ORDER BY o.nombre")
    List<OpcionDeRespuesta> buscarPorNombre(@Param("nombre") String nombre);

    // el nombre es único (incluso entre las dadas de baja)
    boolean existsByNombreIgnoreCase(String nombre);

    default boolean existeNombre(String nombre) { return existsByNombreIgnoreCase(nombre); }

    // cantidad de opciones de preguntas que usan algún ítem de este conjunto (activas o no)
    @Query("SELECT COUNT(o) FROM Opcion o WHERE o.itemOpcion.opcionDeRespuesta.idOpcionDeRespuesta = :id")
    long contarUsos(@Param("id") int idOpcionDeRespuesta);

    default boolean estaEnUso(int idOpcionDeRespuesta) { return contarUsos(idOpcionDeRespuesta) > 0; }

    // cantidad de preguntas activas que usan este conjunto
    @Query("""
            SELECT COUNT(DISTINCT o.pregunta.idPregunta) FROM Opcion o
            WHERE o.estaActiva = true AND o.pregunta.estaActiva = true
              AND o.itemOpcion.opcionDeRespuesta.idOpcionDeRespuesta = :id
            """)
    long contarPreguntasActivas(@Param("id") int idOpcionDeRespuesta);
}
