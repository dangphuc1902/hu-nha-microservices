package com.fpm_2025.api_gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.cors.reactive.CorsConfigurationSource;

import com.fpm2025.security.jwt.JwtTokenProvider;
import com.fpm_2025.api_gateway.filter.JwtAuthenticationFilter;
import com.fpm_2025.api_gateway.filter.TokenBlacklist;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(
            ServerHttpSecurity http,
            CorsConfigurationSource corsConfigurationSource,
            JwtTokenProvider jwtTokenProvider,
            TokenBlacklist tokenBlacklist) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .authorizeExchange(exchange -> exchange
                        // Public endpoints
                        .pathMatchers("/api/v1/auth/**").permitAll()
                        
                        // Actuator endpoints
                        .pathMatchers("/actuator/health", "/actuator/health/**", "/actuator/info").permitAll()
                        
                        // Swagger/OpenAPI endpoints
                        .pathMatchers("/swagger-ui/**", "/v3/api-docs/**", "/swagger-resources/**").permitAll()
                        
                        // Chi wallet-service goi noi bo. Mo ra ngoai thi ai cung tra duoc email nao da dang ky
                        .pathMatchers("/api/v1/users/find-by-email").denyAll()

                        // Fallback endpoint
                        .pathMatchers("/fallback").permitAll()
                        
                        // All other requests need authentication
                        .anyExchange().authenticated()
                )
                .addFilterAt(new JwtAuthenticationFilter(jwtTokenProvider, tokenBlacklist), SecurityWebFiltersOrder.AUTHENTICATION)
                .build();
    }
}