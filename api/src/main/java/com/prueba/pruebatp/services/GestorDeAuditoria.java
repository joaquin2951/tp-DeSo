package com.prueba.pruebatp.services;

import com.prueba.pruebatp.DAO.IRegistroAuditoriaDAO;
import com.prueba.pruebatp.DAO.IUsuarioDAO;
import com.prueba.pruebatp.domain.RegistroAuditoria;
import com.prueba.pruebatp.domain.Usuario;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GestorDeAuditoria {

    private final IUsuarioDAO usuarioDAO;
    private final IRegistroAuditoriaDAO registroAuditoriaDAO;

    @Autowired
    public GestorDeAuditoria(IUsuarioDAO usuarioDAO, IRegistroAuditoriaDAO registroAuditoriaDAO) {
        this.usuarioDAO = usuarioDAO;
        this.registroAuditoriaDAO = registroAuditoriaDAO;
    }

    /** Se ejecuta dentro de la transacción del gestor que audita, así queda todo o nada. */
    @Transactional
    public void registrar(int idUsuario, String accion, String entidadAfectada, int idEntidadAfectada) {
        Usuario usuario = usuarioDAO.buscarPorId(idUsuario)
                .orElseThrow(() -> new IllegalArgumentException("No existe el usuario " + idUsuario));
        registroAuditoriaDAO.guardar(new RegistroAuditoria(usuario, accion, entidadAfectada, idEntidadAfectada));
    }
}
