package com.hoatv.spring.cloud.app;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.web.server.ServerAuthenticationEntryPoint;
import org.springframework.web.reactive.function.client.WebClient;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SecurityConfigTest {

    private final SecurityConfig securityConfig = new SecurityConfig(
            new KeycloakLogoutHandler(
                    WebClient.builder(),
                    "http://localhost:6080/realms/pman-realm",
                    "http://localhost:6084",
                    "http://localhost:6084"
            ),
            null
    );

    @Test
    void apiRequestsReturn401WhenUnauthenticated() {
        ServerAuthenticationEntryPoint entryPoint = securityConfig.authenticationEntryPoint();
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/userinfo").build()
        );

        entryPoint.commence(exchange, new AuthenticationCredentialsNotFoundException("unauthenticated")).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void nonApiRequestsRedirectToKeycloakLoginWhenUnauthenticated() {
        ServerAuthenticationEntryPoint entryPoint = securityConfig.authenticationEntryPoint();
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/").build()
        );

        entryPoint.commence(exchange, new AuthenticationCredentialsNotFoundException("unauthenticated")).block();

        assertEquals(HttpStatus.FOUND, exchange.getResponse().getStatusCode());
        assertEquals("/oauth2/authorization/keycloak", exchange.getResponse().getHeaders().getLocation().toString());
    }
}
