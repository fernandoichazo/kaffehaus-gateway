package com.maestria.kaffehaus.gateway.Presentation.Seguridad;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

@Configuration
public class SecurityConfig {

    @Bean
    public FilterRegistrationBean<CorsFilter> filtroCors(@Value("${seguridad.cors.origenes-permitidos}") String[] origenesPermitidos) {
        FilterRegistrationBean<CorsFilter> registro = new FilterRegistrationBean<>(new CorsFilter(fuenteCors(origenesPermitidos)));
        registro.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registro;
    }

    @Bean
    public JwtDecoder decodificadorDeTokens(
            @Value("${seguridad.keycloak.url-de-claves}") String urlDeClaves,
            @Value("${seguridad.keycloak.emisor}") String emisor,
            @Value("${seguridad.keycloak.audiencia}") String audiencia) {
        return DecodificadorDeTokens.remoto(urlDeClaves, emisor, audiencia);
    }

    @Bean
    public FilterRegistrationBean<FiltroDeTokenDeAcceso> filtroDeTokenDeAcceso(
            JwtDecoder decodificadorDeTokens,
            EscritorDeErrorHttp escritorDeErrorHttp) {
        FilterRegistrationBean<FiltroDeTokenDeAcceso> registro = new FilterRegistrationBean<>(
                new FiltroDeTokenDeAcceso(decodificadorDeTokens, escritorDeErrorHttp));
        registro.setOrder(Ordered.HIGHEST_PRECEDENCE + 1);
        return registro;
    }

    static UrlBasedCorsConfigurationSource fuenteCors(String[] origenesPermitidos) {
        List<String> origenes = Arrays.stream(origenesPermitidos == null ? new String[0] : origenesPermitidos)
                .map(String::trim)
                .filter(origen -> !origen.isEmpty())
                .toList();
        if (origenes.isEmpty() || origenes.contains("*")) {
            throw new IllegalStateException(
                    "seguridad.cors.origenes-permitidos (CORS_ORIGENES) debe enumerar los origenes del frontend; el comodin '*' no esta permitido");
        }

        CorsConfiguration configuracion = new CorsConfiguration();
        configuracion.setAllowedOriginPatterns(origenes);
        configuracion.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuracion.setAllowedHeaders(List.of("*"));
        configuracion.setAllowCredentials(false);
        configuracion.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource fuente = new UrlBasedCorsConfigurationSource();
        fuente.registerCorsConfiguration("/**", configuracion);
        return fuente;
    }
}
