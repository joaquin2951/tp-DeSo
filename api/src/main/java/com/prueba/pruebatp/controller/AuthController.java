package com.prueba.pruebatp.controller;

import com.prueba.pruebatp.DTO.ErrorRespuestaDTO;
import com.prueba.pruebatp.DTO.LoginResponse;
import com.prueba.pruebatp.DTO.SesionCandidatoDTO;
import com.prueba.pruebatp.DTO.UsuarioDTO;
import com.prueba.pruebatp.DTO.request.LoginCandidatoRequest;
import com.prueba.pruebatp.DTO.request.LoginConsultorRequest;
import com.prueba.pruebatp.enums.TipoDeLogueo;
import com.prueba.pruebatp.seguridad.DatosDeSesion;
import com.prueba.pruebatp.seguridad.JwtServicio;
import com.prueba.pruebatp.seguridad.TokenEmitido;
import com.prueba.pruebatp.services.GestorDeAutenticacion;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Login de consultores y candidatos. Son los únicos endpoints públicos de la API: el interceptor de
 * autenticación no los controla. Si el login es correcto, devuelven el token que se usa en el resto de los pedidos.
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticación", description = "Login de consultores y candidatos (CU01)")
@SecurityRequirements
public class AuthController {

    private final GestorDeAutenticacion gestorDeAutenticacion;
    private final JwtServicio jwtServicio;

    public AuthController(GestorDeAutenticacion gestorDeAutenticacion, JwtServicio jwtServicio) {
        this.gestorDeAutenticacion = gestorDeAutenticacion;
        this.jwtServicio = jwtServicio;
    }

    /**
     * Login del consultor con usuario y contraseña.
     *
     * @param datos usuario y contraseña
     * @return el token y los datos del consultor
     */
    @PostMapping("/consultor")
    @Operation(summary = "Login del consultor", description = "Demo: usuario ADMIN, contraseña 123.")
    @ApiResponse(responseCode = "200", description = "Login correcto")
    @ApiResponse(responseCode = "401", description = "El usuario o la contraseña no son válidos",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public LoginResponse loginConsultor(@Valid @RequestBody LoginConsultorRequest datos) {
        UsuarioDTO consultor = gestorDeAutenticacion.autenticarConsultor(datos.usuario(), datos.contrasenia());
        DatosDeSesion sesion = new DatosDeSesion(TipoDeLogueo.CONSULTOR, consultor.getIdUsuario(), null,
                consultor.getNombre(), consultor.getApellido());
        return responder(sesion);
    }

    /**
     * Login del candidato con su documento y la clave del cuestionario.
     *
     * @param datos tipo y número de documento, y clave
     * @return el token y los datos del candidato
     */
    @PostMapping("/candidato")
    @Operation(summary = "Login del candidato",
            description = "Demo: DNI 29123456, clave DEMO0011. El token incluye el cuestionario con el que ingresó.")
    @ApiResponse(responseCode = "200", description = "Login correcto")
    @ApiResponse(responseCode = "401", description = "Datos inválidos o sin cuestionario activo",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    @ApiResponse(responseCode = "403", description = "Superó la cantidad de accesos; el cuestionario queda INCOMPLETO",
            content = @Content(schema = @Schema(implementation = ErrorRespuestaDTO.class)))
    public LoginResponse loginCandidato(@Valid @RequestBody LoginCandidatoRequest datos) {
        SesionCandidatoDTO candidato = gestorDeAutenticacion.autenticarCandidato(
                datos.tipoDocumento(), datos.nroDocumento(), datos.clave());
        DatosDeSesion sesion = new DatosDeSesion(TipoDeLogueo.CANDIDATO, candidato.legajo(),
                candidato.idCuestionario(), candidato.nombre(), candidato.apellido());
        return responder(sesion);
    }

    private LoginResponse responder(DatosDeSesion sesion) {
        TokenEmitido token = jwtServicio.emitir(sesion);
        return new LoginResponse(token.token(), sesion.rol(), sesion.id(), sesion.nombre(), sesion.apellido(),
                token.expiraEn());
    }
}
