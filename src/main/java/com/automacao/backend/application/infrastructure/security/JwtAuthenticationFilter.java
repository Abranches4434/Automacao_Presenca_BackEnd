package com.automacao.backend.application.infrastructure.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.AllArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@AllArgsConstructor
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final RestAuthenticationEntryPoint authenticationEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring(BEARER_PREFIX.length()).trim();
        if (token.isEmpty()) {
            filterChain.doFilter(request, response);
            return;
        }

        AuthenticatedUser principal;
        try {
            Jwt jwt = jwtService.validar(token);
            principal = jwtService.toAuthenticatedUser(jwt);
        } catch (JwtException | IllegalArgumentException ex) {
            SecurityContextHolder.clearContext();
            authenticationEntryPoint.commence(request, response, new BadCredentialsException("Token inválido ou expirado.", ex));
            return;
        }

        // SEC-02: com senha temporária, só é possível trocar a senha, consultar o perfil e sair
        if (principal.isSenhaTemporaria() && !liberadoComSenhaTemporaria(request)) {
            accessDeniedHandler.handle(request, response, new TrocaSenhaObrigatoriaException());
            return;
        }

        var authentication = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authentication);
        filterChain.doFilter(request, response);
    }

    private boolean liberadoComSenhaTemporaria(HttpServletRequest request) {
        String metodo = request.getMethod();
        String rota = request.getRequestURI().substring(request.getContextPath().length());
        return ("PATCH".equals(metodo) && "/me/senha".equals(rota))
            || ("GET".equals(metodo) && "/me".equals(rota))
            || ("POST".equals(metodo) && rota.startsWith("/auth/"));
    }
}
