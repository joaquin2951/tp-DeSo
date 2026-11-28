package com.prueba.pruebatp.DAO;

import com.prueba.pruebatp.domain.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface IUsuarioDAO extends JpaRepository<Usuario, Integer> {
    // Usado en autenticación del consultor
    @Query("SELECT u FROM Usuario u WHERE u.nombreUsuario = :nombreUsuario")
    public Optional<Usuario> buscarPorNombreUsuario(@Param("nombreUsuario") String nombreUsuario);

    // Usado en autenticación del candidato
    @Query("SELECT u FROM Usuario u WHERE u.tipoDocumento = :tipoDoc AND u.nroDocumento = :nroDoc")
    public Optional<Usuario> buscarPorDocumento(@Param("tipoDoc") String tipoDoc, @Param("nroDoc") String nroDoc);

    default Optional<Usuario> buscarPorId(int idUsuario) {
        return findById(idUsuario);
    }
}
