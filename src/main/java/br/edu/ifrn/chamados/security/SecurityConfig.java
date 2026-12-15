package br.edu.ifrn.chamados.security;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
        private final JsonAuthenticationEntryPoint authenticationEntryPoint;
        private final JsonAccessDeniedHandler accessDeniedHandler;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.POST, "/auth/login", "/auth/registrar").permitAll()
                    .requestMatchers(HttpMethod.GET,
                        "/setores", "/setores/*", "/setores/*/categorias",
                        "/categorias", "/categorias/*",
                        "/usuarios/me", "/usuarios/*/chamados")
                    .authenticated()
                    .requestMatchers(HttpMethod.POST, "/setores/**", "/categorias/**").hasRole("ADMIN")
                    .requestMatchers(HttpMethod.PUT, "/setores/**", "/categorias/**").hasRole("ADMIN")
                    .requestMatchers(HttpMethod.DELETE, "/setores/**", "/categorias/**").hasRole("ADMIN")
            .requestMatchers("/usuarios/**").hasRole("ADMIN")
                    .requestMatchers(HttpMethod.POST, "/chamados").hasRole("SOLICITANTE")
                    .requestMatchers(HttpMethod.GET, "/chamados")
                    .hasAnyRole("ADMIN", "SOLICITANTE", "TECNICO")
                    .requestMatchers(HttpMethod.GET, "/chamados/*")
                    .hasAnyRole("ADMIN", "SOLICITANTE", "TECNICO")
                    .requestMatchers(HttpMethod.POST, "/chamados/*/interacoes")
                    .hasAnyRole("SOLICITANTE", "TECNICO")
                    .requestMatchers(HttpMethod.PATCH, "/chamados/*/assumir", "/chamados/*/resolver")
                    .hasRole("TECNICO")
                    .requestMatchers(HttpMethod.PATCH, "/chamados/*/cancelar").hasRole("SOLICITANTE")
                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}