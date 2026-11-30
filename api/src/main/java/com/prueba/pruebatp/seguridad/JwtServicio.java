package com.prueba.pruebatp.seguridad;

import com.prueba.pruebatp.enums.TipoDeLogueo;
import com.prueba.pruebatp.exception.NoAutenticadoException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/**
 * Crea y valida los tokens JWT de la sesion.
 * <p>
 * El token está firmado con una clave secreta (HMAC-SHA): el frontend puede leer su contenido, pero no
 * modificarlo, porque la firma dejaría de coincidir.
 */
@Service
public class JwtServicio {

    private static final String CLAIM_ROL = "rol";
    private static final String CLAIM_NOMBRE = "nombre";
    private static final String CLAIM_APELLIDO = "apellido";
    private static final String CLAIM_ID_CUESTIONARIO = "idCuestionario";
    private static final int LARGO_MINIMO_CLAVE = 32;

    private final SecretKey clave;
    private final Duration duracionConsultor;
    private final Duration duracionCandidato;

    public JwtServicio(@Value("${app.jwt.secreto}") String secreto,
                       @Value("${app.jwt.duracion-consultor-minutos}") long minutosConsultor,
                       @Value("${app.jwt.duracion-candidato-minutos}") long minutosCandidato) {
        byte[] bytes = secreto.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < LARGO_MINIMO_CLAVE) {
            throw new IllegalStateException("app.jwt.secreto debe tener al menos " + LARGO_MINIMO_CLAVE + " caracteres");
        }
        this.clave = Keys.hmacShaKeyFor(bytes);
        this.duracionConsultor = Duration.ofMinutes(minutosConsultor);
        this.duracionCandidato = Duration.ofMinutes(minutosCandidato);
    }

    /**
     * Firma un token con los datos de la sesion.
     *
     * @param datos usuario que acaba de iniciar sesión
     * @return el token y su vencimiento
     */
    public TokenEmitido emitir(DatosDeSesion datos) {
        Instant ahora = Instant.now();
        Instant expiraEn = ahora.plus(datos.rol() == TipoDeLogueo.CONSULTOR ? duracionConsultor : duracionCandidato);

        JwtBuilder builder = Jwts.builder()
                .subject(String.valueOf(datos.id()))
                .claim(CLAIM_ROL, datos.rol().name())
                .claim(CLAIM_NOMBRE, datos.nombre())
                .claim(CLAIM_APELLIDO, datos.apellido())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(expiraEn))
                .signWith(clave);
        if (datos.idCuestionario() != null) {
            builder.claim(CLAIM_ID_CUESTIONARIO, datos.idCuestionario());
        }
        return new TokenEmitido(builder.compact(), expiraEn);
    }

    /**
     * Verifica la firma y el vencimiento del token y devuelve los datos que trae.
     *
     * @param token el JWT recibido en el encabezado {@code Authorization}
     * @return los datos de la sesión
     * @throws NoAutenticadoException si el token está vencido, mal formado o con una firma que no coincide
     */
    public DatosDeSesion validar(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(clave)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            Number idCuestionario = claims.get(CLAIM_ID_CUESTIONARIO, Number.class);
            return new DatosDeSesion(
                    TipoDeLogueo.valueOf(claims.get(CLAIM_ROL, String.class)),
                    Integer.parseInt(claims.getSubject()),
                    idCuestionario == null ? null : idCuestionario.intValue(),
                    claims.get(CLAIM_NOMBRE, String.class),
                    claims.get(CLAIM_APELLIDO, String.class));
        } catch (JwtException | IllegalArgumentException e) {
            throw new NoAutenticadoException("La sesión venció o no es válida. Vuelva a ingresar.");
        }
    }
}
