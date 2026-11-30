package com.prueba.pruebatp.config;

import com.prueba.pruebatp.seguridad.InterceptorDeAutenticacion;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configuración web de la API.
 * <ul>
 *     <li>CORS: permite que el frontend (otro origen, por defecto http://localhost:3000) llame a la API desde el
 *     navegador. Los orígenes se configuran con {@code app.cors.origenes}.</li>
 *     <li>Autenticación: registra el {@link InterceptorDeAutenticacion} en toda la API, salvo en el login.</li>
 * </ul>
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final String[] origenesPermitidos;
    private final InterceptorDeAutenticacion interceptorDeAutenticacion;

    public WebConfig(@Value("${app.cors.origenes}") String[] origenesPermitidos,
                     InterceptorDeAutenticacion interceptorDeAutenticacion) {
        this.origenesPermitidos = origenesPermitidos;
        this.interceptorDeAutenticacion = interceptorDeAutenticacion;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(origenesPermitidos)
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                //para que el frontend pueda leer el nombre de los archivos descargados
                .exposedHeaders("Content-Disposition");
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(interceptorDeAutenticacion)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/auth/**");
    }
}
