package com.maestria.kaffehaus.gateway.Presentation.Seguridad;

import java.io.IOException;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class FiltroDeTokenDeAcceso extends OncePerRequestFilter {

    static final String FALTA_TOKEN = "Falta la cabecera Authorization con un token Bearer valido";
    static final String TOKEN_INVALIDO = "El token no es valido o ha expirado";
    private static final String PREFIJO_BEARER = "Bearer ";

    private final JwtDecoder decodificador;
    private final EscritorDeErrorHttp escritorDeErrorHttp;

    public FiltroDeTokenDeAcceso(JwtDecoder decodificador, EscritorDeErrorHttp escritorDeErrorHttp) {
        this.decodificador = decodificador;
        this.escritorDeErrorHttp = escritorDeErrorHttp;
    }

    static boolean esPublica(HttpServletRequest request) {
        String ruta = request.getRequestURI().substring(request.getContextPath().length());
        String metodo = request.getMethod();
        return HttpMethod.OPTIONS.matches(metodo)
                || ruta.startsWith("/api/v1/interno/") || ruta.equals("/api/v1/interno")
                || (HttpMethod.GET.matches(metodo) && ruta.equals("/api/v1/salud"))
                || (HttpMethod.POST.matches(metodo) && ruta.equals("/api/v1/seed"));
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return esPublica(request);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String cabecera = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (cabecera == null || !cabecera.startsWith(PREFIJO_BEARER) || cabecera.substring(PREFIJO_BEARER.length()).isBlank()) {
            escritorDeErrorHttp.escribir(response, 401, EscritorDeErrorHttp.TIPO_AUTORIZACION, FALTA_TOKEN);
            return;
        }
        if (!esValido(cabecera.substring(PREFIJO_BEARER.length()).trim())) {
            escritorDeErrorHttp.escribir(response, 401, EscritorDeErrorHttp.TIPO_AUTORIZACION, TOKEN_INVALIDO);
            return;
        }
        filterChain.doFilter(request, response);
    }

    private boolean esValido(String token) {
        try {
            decodificador.decode(token);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }
}
