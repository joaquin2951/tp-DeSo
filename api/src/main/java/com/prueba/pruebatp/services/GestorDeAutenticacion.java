package com.prueba.pruebatp.services;

import com.prueba.pruebatp.DAO.ICandidatoDAO;
import com.prueba.pruebatp.DAO.ICuestionarioDAO;
import com.prueba.pruebatp.DAO.IUsuarioDAO;
import com.prueba.pruebatp.DTO.SesionCandidatoDTO;
import com.prueba.pruebatp.DTO.UsuarioDTO;
import com.prueba.pruebatp.domain.Candidato;
import com.prueba.pruebatp.domain.Consultor;
import com.prueba.pruebatp.domain.Cuestionario;
import com.prueba.pruebatp.domain.Usuario;
import org.hibernate.Hibernate;
import com.prueba.pruebatp.enums.EstadoCuestionario;
import com.prueba.pruebatp.exception.CredencialesInvalidasException;
import com.prueba.pruebatp.exception.LimiteDeAccesosException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Autenticación de consultores y candidatos. Ante datos inválidos lanza
 * {@link CredencialesInvalidasException}, con un mensaje que no indica cuál de los datos falló.
 */
@Service
public class GestorDeAutenticacion {

    public static final String MSG_CONSULTOR_INVALIDO = "El usuario o la contraseña no son válidos";
    public static final String MSG_CANDIDATO_INVALIDO = "Los datos ingresados no son válidos o no existe un cuestionario para el Candidato";
    public static final String MSG_LIMITE_ACCESOS =
            "Ha superado la cantidad de accesos permitidos para completar el cuestionario";

    private final GestorLDAP gestorLDAP;
    private final IUsuarioDAO usuarioDAO;
    private final ICandidatoDAO candidatoDAO;
    private final ICuestionarioDAO cuestionarioDAO;

    @Autowired
    public GestorDeAutenticacion(GestorLDAP gestorLDAP, IUsuarioDAO usuarioDAO,
                                 ICandidatoDAO candidatoDAO, ICuestionarioDAO cuestionarioDAO) {
        this.gestorLDAP = gestorLDAP;
        this.usuarioDAO = usuarioDAO;
        this.candidatoDAO = candidatoDAO;
        this.cuestionarioDAO = cuestionarioDAO;
    }

    /**
     * Valida las credenciales del consultor contra el LDAP y que tenga el rol Consultor activo en el sistema.
     *
     * @param usuario     nombre de usuario
     * @param contrasenia contraseña
     * @return los datos del consultor
     * @throws CredencialesInvalidasException si el usuario o la contraseña no son válidos
     */
    @Transactional(readOnly = true)
    public UsuarioDTO autenticarConsultor(String usuario, String contrasenia) {
        if (!gestorLDAP.validarCredenciales(usuario, contrasenia)) {
            throw new CredencialesInvalidasException(MSG_CONSULTOR_INVALIDO);
        }

        // Además de estar en el LDAP, el usuario debe existir en el sistema con el rol Consultor activo
        Usuario u = usuarioDAO.buscarPorNombreUsuario(usuario)
                .orElseThrow(() -> new CredencialesInvalidasException(MSG_CONSULTOR_INVALIDO));

        boolean esConsultorActivo = u.getRoles().stream()
                .anyMatch(r -> r.isEstaActivo() && Hibernate.unproxy(r) instanceof Consultor);
        if (!esConsultorActivo) {
            throw new CredencialesInvalidasException(MSG_CONSULTOR_INVALIDO);
        }

        return new UsuarioDTO(u.getIdUsuario(), u.getNombreUsuario(), u.getNombre(), u.getApellido());
    }

    /**
     * Valida el documento del candidato y la clave de su cuestionario activo o en proceso.
     * <p>
     * noRollbackFor: si se superó el límite de accesos, el cuestionario queda INCOMPLETO aunque se lance la
     * excepción. Sin esto, la transacción se desharía y el cambio de estado se perdería.
     *
     * @param tipoDoc tipo de documento (DNI, LE, LC o PP)
     * @param nroDoc  número de documento
     * @param clave   clave de acceso del cuestionario
     * @return el candidato y el id del cuestionario con el que ingresa
     * @throws CredencialesInvalidasException si los datos no son válidos o no tiene un cuestionario activo
     * @throws LimiteDeAccesosException       si ya usó todos los accesos permitidos
     */
    @Transactional(noRollbackFor = LimiteDeAccesosException.class)
    public SesionCandidatoDTO autenticarCandidato(String tipoDoc, String nroDoc, String clave) {
        Candidato candidato = candidatoDAO.buscarPorDocumento(tipoDoc, nroDoc)
                .filter(Candidato::isEstaActivo)
                .orElseThrow(() -> new CredencialesInvalidasException(MSG_CANDIDATO_INVALIDO));

        // La clave de acceso pertenece al cuestionario activo o en proceso del candidato
        Cuestionario cuestionario = cuestionarioDAO.buscarActivoPorCandidato(candidato.getLegajoCandidato())
                .filter(c -> c.getClaveAcceso().equals(clave))
                .orElseThrow(() -> new CredencialesInvalidasException(MSG_CANDIDATO_INVALIDO));

        // Límite de accesos permitidos: el cuestionario pasa a INCOMPLETO
        if (cuestionario.getCantidadAccesos() >= cuestionario.getAccesosPermitidos()) {
            cuestionario.actualizarEstado(EstadoCuestionario.INCOMPLETO);
            cuestionarioDAO.modificar(cuestionario);
            throw new LimiteDeAccesosException(MSG_LIMITE_ACCESOS);
        }

        return new SesionCandidatoDTO(candidato.getLegajoCandidato(),
                candidato.getUsuario().getNombre(), candidato.getUsuario().getApellido(),
                cuestionario.getIdCuestionario());
    }
}
