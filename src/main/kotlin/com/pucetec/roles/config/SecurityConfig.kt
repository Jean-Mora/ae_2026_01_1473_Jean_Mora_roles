package com.pucetec.roles.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter
import org.springframework.security.web.SecurityFilterChain

/**
 * Autorización por roles a partir de los grupos de Cognito.
 *
 * - El endpoint de espacios disponibles es PÚBLICO.
 * - Crear espacios exige el rol ADMIN.
 * - Registrar entrada/salida exige el rol USER.
 * - Cualquier otra ruta privada exige, al menos, un JWT válido emitido por Cognito.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
class SecurityConfig {

    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .csrf { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests { auth ->
                // PÚBLICO: consultar espacios disponibles.
                auth.requestMatchers(HttpMethod.GET, "/parking-spaces/available").permitAll()
                // Solo ADMIN puede crear espacios.
                auth.requestMatchers(HttpMethod.POST, "/parking-spaces").hasRole("ADMIN")
                // Solo USER puede registrar entrada/salida.
                auth.requestMatchers(HttpMethod.POST, "/tickets/**").hasRole("USER")
                // Cualquier otra ruta exige, como mínimo, token válido.
                auth.anyRequest().authenticated()
            }
            // Resource Server: valida firma, emisor (iss) y expiración (exp) del JWT contra el
            // JWKS de Cognito (tomado del issuer-uri de application.yaml). Sin token válido -> 401.
            .oauth2ResourceServer { oauth2 ->
                oauth2.jwt { jwt -> jwt.jwtAuthenticationConverter(cognitoGroupsConverter()) }
            }
        return http.build()
    }

    // Convierte el claim "cognito:groups" del JWT (p.ej. ["ADMIN"]) en authorities de Spring
    // con el prefijo ROLE_ (p.ej. "ROLE_ADMIN"), que es lo que busca hasRole("ADMIN").
    private fun cognitoGroupsConverter(): JwtAuthenticationConverter {
        val converter = JwtAuthenticationConverter()
        converter.setJwtGrantedAuthoritiesConverter { jwt ->
            val groups = jwt.getClaimAsStringList("cognito:groups") ?: emptyList()
            groups.map { SimpleGrantedAuthority("ROLE_$it") }
        }
        return converter
    }
}
