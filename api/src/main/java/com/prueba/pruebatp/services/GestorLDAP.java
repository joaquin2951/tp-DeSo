package com.prueba.pruebatp.services;

import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Simula el directorio LDAP externo de la organización. Las credenciales del consultor se validan acá
 * y no en la base de datos. En una versión real lo tendriamos que reemplazar por una consulta al servidor LDAP.
 */
@Service
public class GestorLDAP {

    // usuario -> contraseña
    private static final Map<String, String> DIRECTORIO = Map.of("ADMIN", "123",
        "MGARCIA", "123",
        "RPEREZ", "123");

    public Boolean validarCredenciales(String usuario, String contrasenia) {
        if (usuario == null || contrasenia == null) return false;
        return contrasenia.equals(DIRECTORIO.get(usuario));
    }
}
