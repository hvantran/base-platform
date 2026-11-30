package com.hoatv.spring.cloud.app;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.DelegatingServerAuthenticationEntryPoint;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.ServerAuthenticationEntryPoint;
import org.springframework.security.web.server.authentication.HttpStatusServerEntryPoint;
import org.springframework.security.web.server.authentication.RedirectServerAuthenticationEntryPoint;
import org.springframework.security.web.server.context.WebSessionServerSecurityContextRepository;
import org.springframework.security.web.server.util.matcher.ServerWebExchangeMatchers;

/**
 * Security configuration for Spring Cloud Gateway with Keycloak integration.
 * Implements the backoffice pattern with session-based OAuth2 authentication.
 * 
 * Related to hvantran/project-management#187
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    private final KeycloakLogoutHandler keycloakLogoutHandler;
    private final OAuth2LoginSuccessHandler oAuth2LoginSuccessHandler;

    public SecurityConfig(
            KeycloakLogoutHandler keycloakLogoutHandler,
            @Lazy OAuth2LoginSuccessHandler oAuth2LoginSuccessHandler) {
        this.keycloakLogoutHandler = keycloakLogoutHandler;
        this.oAuth2LoginSuccessHandler = oAuth2LoginSuccessHandler;
    }
    
    /**
     * Security context repository that stores authentication in WebSession (cookies)
     */
    @Bean
    public WebSessionServerSecurityContextRepository securityContextRepository() {
        return new WebSessionServerSecurityContextRepository();
    }

    @Bean
    public SecurityWebFilterChain springSecurityFilterChain(
            ServerHttpSecurity http,
            WebSessionServerSecurityContextRepository securityContextRepository) {
        http
            // CORS configuration for browser calls from UI host
            .cors(cors -> {})
            
            // Explicitly configure security context repository to use WebSession
            .securityContextRepository(securityContextRepository)
            
            // OAuth2 Login for user authentication (session-based)
            .oauth2Login(oauth2 -> oauth2
                .authenticationSuccessHandler(oAuth2LoginSuccessHandler)
            )
            
            // Return 401 for /api/** calls instead of redirecting XHR/fetch to Keycloak
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint(authenticationEntryPoint())
            )
            
            // Authorization rules
            .authorizeExchange(exchanges -> exchanges
                // Allow CORS preflight requests (OPTIONS)
                .pathMatchers(org.springframework.http.HttpMethod.OPTIONS, "/**").permitAll()

                // OAuth2 login, callback, and logout endpoints
                .pathMatchers("/oauth2/**", "/login/**", "/logout").permitAll()
                
                // Public endpoints
                .pathMatchers("/actuator/health", "/actuator/info").permitAll()
                
                // Actuator endpoints require authentication
                .pathMatchers("/actuator/**").authenticated()
                
                // API endpoints require authentication
                // Fine-grained authorization is handled by downstream services
                .pathMatchers("/api/**").authenticated()
                
                // All other requests require authentication
                .anyExchange().authenticated()
            )
            
            // Logout configuration with Keycloak SSO logout (supports both GET and POST)
            .logout(logout -> logout
                .requiresLogout(org.springframework.security.web.server.util.matcher.ServerWebExchangeMatchers.pathMatchers("/logout"))
                .logoutSuccessHandler(keycloakLogoutHandler)
            )
            
            // Disable form login and HTTP basic (using OAuth2 only)
            .httpBasic(httpBasic -> httpBasic.disable())
            .formLogin(formLogin -> formLogin.disable())
            
            // CSRF can be disabled for stateless API gateway
            .csrf(csrf -> csrf.disable());
            
        return http.build();
    }

    @Bean
    public ServerAuthenticationEntryPoint authenticationEntryPoint() {
        DelegatingServerAuthenticationEntryPoint entryPoint = new DelegatingServerAuthenticationEntryPoint(
                new DelegatingServerAuthenticationEntryPoint.DelegateEntry(
                        ServerWebExchangeMatchers.pathMatchers("/api/**"),
                        new HttpStatusServerEntryPoint(HttpStatus.UNAUTHORIZED)
                )
        );
        entryPoint.setDefaultEntryPoint(new RedirectServerAuthenticationEntryPoint("/oauth2/authorization/keycloak"));
        return entryPoint;
    }
}
