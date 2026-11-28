package com.prueba.pruebatp.services;

import com.prueba.pruebatp.DAO.IConfiguracionDAO;
import com.prueba.pruebatp.DAO.ICuestionarioDAO;
import com.prueba.pruebatp.DAO.IRegistroEjecucionProcesoDAO;
import com.prueba.pruebatp.domain.ConfiguracionSistema;
import com.prueba.pruebatp.domain.Cuestionario;
import com.prueba.pruebatp.domain.RegistroEjecucionProceso;
import com.prueba.pruebatp.enums.EstadoCuestionario;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Finalizar cuestionarios. El actor es el Sistema: lo dispara periódicamente PlanificadorDeProcesos.
 */
@Service
public class GestorDeFinalizacionCuestionarios {

    public static final String NOMBRE_PROCESO = "Finalizar cuestionarios";

    /** Cuántos cuestionarios cambiaron de estado en una ejecución. */
    public record ResultadoFinalizacion(int incompletos, int sinContestar) {
        @Override
        public String toString() {
            return incompletos + " cuestionario(s) pasaron a INCOMPLETO y " + sinContestar
                    + " a SIN_CONTESTAR";
        }
    }

    private final ICuestionarioDAO cuestionarioDAO;
    private final IConfiguracionDAO configuracionDAO;
    private final IRegistroEjecucionProcesoDAO registroEjecucionDAO;

    @Autowired
    public GestorDeFinalizacionCuestionarios(ICuestionarioDAO cuestionarioDAO,
                                             IConfiguracionDAO configuracionDAO,
                                             IRegistroEjecucionProcesoDAO registroEjecucionDAO) {
        this.cuestionarioDAO = cuestionarioDAO;
        this.configuracionDAO = configuracionDAO;
        this.registroEjecucionDAO = registroEjecucionDAO;
    }

    /** transaccion */
    @Transactional
    public ResultadoFinalizacion finalizarCuestionariosVencidos() {
        // EN_PROCESO que superaron el tiempo máximo para completarse -> INCOMPLETO
        int incompletos = 0;
        for (Cuestionario c : cuestionarioDAO.buscarVencidos()) {
            c.actualizarEstado(EstadoCuestionario.INCOMPLETO); // actualiza también la fecha y hora del cambio
            cuestionarioDAO.modificar(c);
            incompletos++;
        }

        // ACTIVO (sin iniciar) que superaron el tiempo máximo permitido en ese estado -> SIN_CONTESTAR
        ConfiguracionSistema configuracion = configuracionDAO.obtener();
        LocalDateTime ahora = LocalDateTime.now();
        int sinContestar = 0;
        for (Cuestionario c : cuestionarioDAO.buscarSinContestar()) {
            LocalDateTime creacion = LocalDateTime.of(c.getFechaCreacion(), c.getHoraCreacion());
            if (creacion.plusHours(configuracion.getTiempoMaximoActivoHoras()).isBefore(ahora)) {
                c.actualizarEstado(EstadoCuestionario.SIN_CONTESTAR);
                cuestionarioDAO.modificar(c);
                sinContestar++;
            }
        }
        return new ResultadoFinalizacion(incompletos, sinContestar);
    }

    /**
     * Registro de ejecucion. Lo pusimos en su propia transacción para que el INICIO quede
     * grabado aunque el procesamiento falle
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarEjecucion(String accion, String detalle) {
        registroEjecucionDAO.guardar(new RegistroEjecucionProceso(NOMBRE_PROCESO, accion, detalle));
    }
}
