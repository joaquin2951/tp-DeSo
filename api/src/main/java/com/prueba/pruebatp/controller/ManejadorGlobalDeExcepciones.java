package com.prueba.pruebatp.controller;

import com.prueba.pruebatp.DTO.ErrorRespuestaDTO;
import com.prueba.pruebatp.exception.AccesoDenegadoException;
import com.prueba.pruebatp.exception.CredencialesInvalidasException;
import com.prueba.pruebatp.exception.CuestionarioNoDisponibleException;
import com.prueba.pruebatp.exception.DatoDuplicadoException;
import com.prueba.pruebatp.exception.EntidadEnUsoException;
import com.prueba.pruebatp.exception.LimiteDeAccesosException;
import com.prueba.pruebatp.exception.NegocioException;
import com.prueba.pruebatp.exception.NoAutenticadoException;
import com.prueba.pruebatp.exception.RecursoNoEncontradoException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Convierte las excepciones que llegan desde los controllers y los gestores en respuestas HTTP con un cuerpo
 * {@link ErrorRespuestaDTO}
 */
@RestControllerAdvice
public class ManejadorGlobalDeExcepciones {

    private static final Logger log = LoggerFactory.getLogger(ManejadorGlobalDeExcepciones.class);

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ErrorRespuestaDTO> noEncontrado(RecursoNoEncontradoException ex, HttpServletRequest pedido) {
        return responder(HttpStatus.NOT_FOUND, ex.getMessage(), pedido);
    }

    @ExceptionHandler({DatoDuplicadoException.class, EntidadEnUsoException.class,
            CuestionarioNoDisponibleException.class})
    public ResponseEntity<ErrorRespuestaDTO> conflicto(NegocioException ex, HttpServletRequest pedido) {
        return responder(HttpStatus.CONFLICT, ex.getMessage(), pedido);
    }

    /**
     * Login fallido o pedido sin un token válido. El frontend los distingue por la ruta: un 401 en
     * {@code /api/auth/**} es un login fallido (muestra el mensaje); en cualquier otra ruta, la sesión venció.
     */
    @ExceptionHandler({CredencialesInvalidasException.class, NoAutenticadoException.class})
    public ResponseEntity<ErrorRespuestaDTO> noAutenticado(NegocioException ex, HttpServletRequest pedido) {
        return responder(HttpStatus.UNAUTHORIZED, ex.getMessage(), pedido);
    }

    /** El usuario está identificado, pero no puede hacer esa operación (rol incorrecto o sin accesos disponibles). */
    @ExceptionHandler({AccesoDenegadoException.class, LimiteDeAccesosException.class})
    public ResponseEntity<ErrorRespuestaDTO> prohibido(NegocioException ex, HttpServletRequest pedido) {
        return responder(HttpStatus.FORBIDDEN, ex.getMessage(), pedido);
    }

    @ExceptionHandler(NegocioException.class)
    public ResponseEntity<ErrorRespuestaDTO> reglaDeNegocio(NegocioException ex, HttpServletRequest pedido) {
        return responder(HttpStatus.BAD_REQUEST, ex.getMessage(), pedido);
    }

    /** Falló la validación de un DTO de entrada anotado con {@code @Valid}: se informa el error de cada campo. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorRespuestaDTO> datosInvalidos(MethodArgumentNotValidException ex,
                                                            HttpServletRequest pedido) {
        Map<String, String> campos = ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(FieldError::getField,
                        error -> error.getDefaultMessage() == null ? "Valor inválido" : error.getDefaultMessage(),
                        (primero, segundo) -> primero,
                        LinkedHashMap::new));
        HttpStatus estado = HttpStatus.BAD_REQUEST;
        ErrorRespuestaDTO cuerpo = new ErrorRespuestaDTO(estado.value(), estado.getReasonPhrase(),
                "Los datos ingresados no son válidos", pedido.getRequestURI(), LocalDateTime.now(), campos);
        return ResponseEntity.status(estado).body(cuerpo);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorRespuestaDTO> cuerpoIlegible(HttpMessageNotReadableException ex,
                                                            HttpServletRequest pedido) {
        return responder(HttpStatus.BAD_REQUEST, "El cuerpo del pedido no tiene un formato válido", pedido);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorRespuestaDTO> parametroInvalido(MethodArgumentTypeMismatchException ex,
                                                               HttpServletRequest pedido) {
        return responder(HttpStatus.BAD_REQUEST,
                "El parámetro '" + ex.getName() + "' tiene un valor inválido", pedido);
    }

    /** Pedido multipart sin el archivo */
    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ErrorRespuestaDTO> archivoFaltante(MissingServletRequestPartException ex,
                                                             HttpServletRequest pedido) {
        return responder(HttpStatus.BAD_REQUEST, "Debe seleccionar el archivo CSV a importar.", pedido);
    }

    /** Archivo mas grande que spring.servlet.multipart.max-file-size (application.properties). */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorRespuestaDTO> archivoMuyGrande(MaxUploadSizeExceededException ex,
                                                              HttpServletRequest pedido) {
        return responder(HttpStatus.CONTENT_TOO_LARGE,
                "El archivo supera el tamaño máximo permitido (5 MB).", pedido);
    }

    /** Un pedido a un endpoint de archivos que no viene como multipart/form-data. */
    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<ErrorRespuestaDTO> pedidoMultipartInvalido(MultipartException ex,
                                                                     HttpServletRequest pedido) {
        return responder(HttpStatus.BAD_REQUEST,
                "El archivo debe enviarse como multipart/form-data en el campo 'archivo'.", pedido);
    }

    /**
     * Validaciones que los gestores todavía informan con {@link IllegalArgumentException}.
     * A medida que se pasen a {@link NegocioException} dejan de llegar acá.
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorRespuestaDTO> argumentoInvalido(IllegalArgumentException ex,
                                                               HttpServletRequest pedido) {
        return responder(HttpStatus.BAD_REQUEST, ex.getMessage(), pedido);
    }

    /** Operación que no se puede hacer en el estado actual (por ejemplo, un cuestionario ya finalizado). */
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorRespuestaDTO> estadoInvalido(IllegalStateException ex, HttpServletRequest pedido) {
        return responder(HttpStatus.CONFLICT, ex.getMessage(), pedido);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorRespuestaDTO> errorGeneral(Exception ex, HttpServletRequest pedido) {
        if (ex instanceof ErrorResponse respuestaDeSpring) {
            HttpStatusCode codigo = respuestaDeSpring.getStatusCode();
            HttpStatus estado = HttpStatus.resolve(codigo.value());
            String descripcion = estado != null ? estado.getReasonPhrase() : "Error";
            ErrorRespuestaDTO cuerpo = new ErrorRespuestaDTO(codigo.value(), descripcion, ex.getMessage(),
                    pedido.getRequestURI());
            return ResponseEntity.status(codigo).body(cuerpo);
        }
        log.error("Error no controlado en {}", pedido.getRequestURI(), ex);
        return responder(HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocurrió un error inesperado. Intente nuevamente más tarde.", pedido);
    }

    private ResponseEntity<ErrorRespuestaDTO> responder(HttpStatus estado, String mensaje, HttpServletRequest pedido) {
        ErrorRespuestaDTO cuerpo = new ErrorRespuestaDTO(estado.value(), estado.getReasonPhrase(), mensaje,
                pedido.getRequestURI());
        return ResponseEntity.status(estado).body(cuerpo);
    }
}
