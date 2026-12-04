package com.prueba.pruebatp.services;

import com.prueba.pruebatp.DAO.ICandidatoDAO;
import com.prueba.pruebatp.DAO.ICuestionarioDAO;
import com.prueba.pruebatp.DAO.IUsuarioDAO;
import com.prueba.pruebatp.DTO.SesionCandidatoDTO;
import com.prueba.pruebatp.DTO.UsuarioDTO;
import com.prueba.pruebatp.domain.Candidato;
import com.prueba.pruebatp.domain.Consultor;
import com.prueba.pruebatp.domain.Cuestionario;
import com.prueba.pruebatp.domain.Evaluacion;
import com.prueba.pruebatp.domain.Rol;
import com.prueba.pruebatp.domain.Usuario;
import com.prueba.pruebatp.enums.EstadoCuestionario;
import com.prueba.pruebatp.exception.CredencialesInvalidasException;
import com.prueba.pruebatp.exception.LimiteDeAccesosException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias de {@link GestorDeAutenticacion}.
 * Cada prueba sigue este patron: se preparan los datos, se llama al método y se
 * comprueba el resultado.
 */
@ExtendWith(MockitoExtension.class)
class GestorDeAutenticacionTest {
    @Mock
    private GestorLDAP gestorLDAP;
    @Mock
    private IUsuarioDAO usuarioDAO;
    @Mock
    private ICandidatoDAO candidatoDAO;
    @Mock
    private ICuestionarioDAO cuestionarioDAO;

    @InjectMocks
    private GestorDeAutenticacion gestor;


    //Consultor
    @Nested
    @DisplayName("autenticarConsultor")
    class AutenticarConsultor {
        @Test
        @DisplayName("con credenciales válidas y rol consultor activo devuelve sus datos")
        void credencialesValidas() {
            Usuario usuario = usuario(10, "ADMIN", "Joaquín", "Hernández");
            agregarRol(usuario, new Consultor(), true);
            when(gestorLDAP.validarCredenciales("ADMIN", "123")).thenReturn(true);
            when(usuarioDAO.buscarPorNombreUsuario("ADMIN")).thenReturn(Optional.of(usuario));

            UsuarioDTO resultado = gestor.autenticarConsultor("ADMIN", "123");

            assertThat(resultado.getIdUsuario()).isEqualTo(10);
            assertThat(resultado.getNombreUsuario()).isEqualTo("ADMIN");
            assertThat(resultado.getNombre()).isEqualTo("Joaquín");
            assertThat(resultado.getApellido()).isEqualTo("Hernández");
        }

        @Test
        @DisplayName("si el LDAP rechaza las credenciales, falla sin consultar la base")
        void ldapRechaza() {
            when(gestorLDAP.validarCredenciales("ADMIN", "mal")).thenReturn(false);

            assertThatThrownBy(() -> gestor.autenticarConsultor("ADMIN", "mal"))
                    .isInstanceOf(CredencialesInvalidasException.class)
                    .hasMessage(GestorDeAutenticacion.MSG_CONSULTOR_INVALIDO);
            verify(usuarioDAO, never()).buscarPorNombreUsuario(anyString());
        }


        @Test
        @DisplayName("si está en el LDAP pero no en el sistema, falla")
        void noExisteEnElSistema() {
            when(gestorLDAP.validarCredenciales("RPEREZ", "123")).thenReturn(true);
            when(usuarioDAO.buscarPorNombreUsuario("RPEREZ")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> gestor.autenticarConsultor("RPEREZ", "123"))
                    .isInstanceOf(CredencialesInvalidasException.class)
                    .hasMessage(GestorDeAutenticacion.MSG_CONSULTOR_INVALIDO);
        }


        @Test
        @DisplayName("si el usuario no tiene el rol consultor, falla")
        void sinRolConsultor() {
            Usuario usuario = usuario(11, "MGARCIA", "María", "García");
            agregarRol(usuario, new Candidato(), true);
            when(gestorLDAP.validarCredenciales("MGARCIA", "123")).thenReturn(true);
            when(usuarioDAO.buscarPorNombreUsuario("MGARCIA")).thenReturn(Optional.of(usuario));

            assertThatThrownBy(() -> gestor.autenticarConsultor("MGARCIA", "123"))
                    .isInstanceOf(CredencialesInvalidasException.class)
                    .hasMessage(GestorDeAutenticacion.MSG_CONSULTOR_INVALIDO);
        }

        @Test
        @DisplayName("si el rol consultor está dado de baja, falla")
        void rolConsultorInactivo() {
            Usuario usuario = usuario(12, "MGARCIA", "María", "García");
            agregarRol(usuario, new Consultor(), false);
            when(gestorLDAP.validarCredenciales("MGARCIA", "123")).thenReturn(true);
            when(usuarioDAO.buscarPorNombreUsuario("MGARCIA")).thenReturn(Optional.of(usuario));

            assertThatThrownBy(() -> gestor.autenticarConsultor("MGARCIA", "123"))
                    .isInstanceOf(CredencialesInvalidasException.class)
                    .hasMessage(GestorDeAutenticacion.MSG_CONSULTOR_INVALIDO);
        }
    }


    //Candidato
    @Nested
    @DisplayName("autenticarCandidato")
    class AutenticarCandidato {

        private static final int LEGAJO = 1011;
        private static final String CLAVE = "DEMO0011";

        @Test
        @DisplayName("con documento y clave correctos devuelve la sesión y suma un acceso")
        void datosValidos() {
            Candidato candidato = candidato(LEGAJO, true);
            Cuestionario cuestionario = cuestionario(55, CLAVE, 0, 3);
            when(candidatoDAO.buscarPorDocumento("DNI", "29123456")).thenReturn(Optional.of(candidato));
            when(cuestionarioDAO.buscarActivoPorCandidato(LEGAJO)).thenReturn(Optional.of(cuestionario));

            SesionCandidatoDTO sesion = gestor.autenticarCandidato("DNI", "29123456", CLAVE);

            assertThat(sesion.legajo()).isEqualTo(LEGAJO);
            assertThat(sesion.nombre()).isEqualTo("Lucía");
            assertThat(sesion.apellido()).isEqualTo("Sosa");
            assertThat(sesion.idCuestionario()).isEqualTo(55);
            assertThat(cuestionario.getEstado()).isEqualTo(EstadoCuestionario.ACTIVO);
            assertThat(cuestionario.getCantidadAccesos()).isZero();
        }

        @Test
        @DisplayName("si el documento no existe, falla sin buscar cuestionarios")
        void documentoInexistente() {
            when(candidatoDAO.buscarPorDocumento("DNI", "1")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> gestor.autenticarCandidato("DNI", "1", CLAVE))
                    .isInstanceOf(CredencialesInvalidasException.class)
                    .hasMessage(GestorDeAutenticacion.MSG_CANDIDATO_INVALIDO);
            verify(cuestionarioDAO, never()).buscarActivoPorCandidato(anyInt());
        }

        @Test
        @DisplayName("si el candidato está dado de baja, falla")
        void candidatoInactivo() {
            when(candidatoDAO.buscarPorDocumento("DNI", "29123456"))
                    .thenReturn(Optional.of(candidato(LEGAJO, false)));

            assertThatThrownBy(() -> gestor.autenticarCandidato("DNI", "29123456", CLAVE))
                    .isInstanceOf(CredencialesInvalidasException.class)
                    .hasMessage(GestorDeAutenticacion.MSG_CANDIDATO_INVALIDO);
            verify(cuestionarioDAO, never()).buscarActivoPorCandidato(anyInt());
        }

        @Test
        @DisplayName("si no tiene un cuestionario activo o en proceso, falla")
        void sinCuestionarioActivo() {
            when(candidatoDAO.buscarPorDocumento("DNI", "29123456"))
                    .thenReturn(Optional.of(candidato(LEGAJO, true)));
            when(cuestionarioDAO.buscarActivoPorCandidato(LEGAJO)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> gestor.autenticarCandidato("DNI", "29123456", CLAVE))
                    .isInstanceOf(CredencialesInvalidasException.class)
                    .hasMessage(GestorDeAutenticacion.MSG_CANDIDATO_INVALIDO);
        }

        @Test
        @DisplayName("si la clave no es la de su cuestionario, falla con el mismo mensaje")
        void claveIncorrecta() {
            when(candidatoDAO.buscarPorDocumento("DNI", "29123456"))
                    .thenReturn(Optional.of(candidato(LEGAJO, true)));
            when(cuestionarioDAO.buscarActivoPorCandidato(LEGAJO))
                    .thenReturn(Optional.of(cuestionario(55, CLAVE, 0, 3)));

            assertThatThrownBy(() -> gestor.autenticarCandidato("DNI", "29123456", "OTRACLAV"))
                    .isInstanceOf(CredencialesInvalidasException.class)
                    .hasMessage(GestorDeAutenticacion.MSG_CANDIDATO_INVALIDO);
        }

        @Test
        @DisplayName("si ya usó todos sus accesos, falla y el cuestionario queda INCOMPLETO")
        void superoLosAccesos() {
            Cuestionario cuestionario = cuestionario(55, CLAVE, 3, 3);
            when(candidatoDAO.buscarPorDocumento("DNI", "29123456"))
                    .thenReturn(Optional.of(candidato(LEGAJO, true)));
            when(cuestionarioDAO.buscarActivoPorCandidato(LEGAJO)).thenReturn(Optional.of(cuestionario));

            assertThatThrownBy(() -> gestor.autenticarCandidato("DNI", "29123456", CLAVE))
                    .isInstanceOf(LimiteDeAccesosException.class);
            assertThat(cuestionario.getEstado()).isEqualTo(EstadoCuestionario.INCOMPLETO);
        }
    }


    //Datos que uso de prueba
    private static Usuario usuario(int id, String nombreUsuario, String nombre, String apellido) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setNombreUsuario(nombreUsuario);
        u.setNombre(nombre);
        u.setApellido(apellido);
        return u;
    }

    private static void agregarRol(Usuario usuario, Rol rol, boolean activo) {
        rol.setEstaActivo(activo);
        rol.setUsuario(usuario);
        usuario.getRoles().add(rol);
    }

    private static Candidato candidato(int legajo, boolean activo) {
        Candidato candidato = new Candidato();
        candidato.setLegajoCandidato(legajo);
        agregarRol(usuario(20, null, "Lucía", "Sosa"), candidato, activo);
        return candidato;
    }

    private static Cuestionario cuestionario(int id, String clave, int accesosUsados, int accesosPermitidos) {
        Cuestionario c = new Cuestionario(clave, EstadoCuestionario.ACTIVO, null, new Evaluacion(),
                accesosPermitidos, 30);
        c.setIdCuestionario(id);
        c.setCantidadAccesos(accesosUsados);
        return c;
    }
}
