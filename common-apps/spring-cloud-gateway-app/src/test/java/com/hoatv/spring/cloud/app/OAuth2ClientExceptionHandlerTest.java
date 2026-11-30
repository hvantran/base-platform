package com.hoatv.spring.cloud.app;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.web.server.WebSession;
import reactor.core.publisher.Mono;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OAuth2ClientExceptionHandlerTest {

    private final OAuth2ClientExceptionHandler handler = new OAuth2ClientExceptionHandler();

    @Test
    void returnsUnauthorizedAndInvalidatesSessionForApiPath() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/action-manager/jobs").build()
        );
        WebSession session = exchange.getSession().block();
        session.getAttributes().put("test", "value");

        OAuth2AuthorizationException ex = new OAuth2AuthorizationException(new OAuth2Error("invalid_grant"));
        handler.handle(exchange, ex).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
        assertTrue(session.isExpired());
    }

    @Test
    void redirectsToLoginAndInvalidatesSessionForNonApiPath() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/dashboard").build()
        );
        WebSession session = exchange.getSession().block();

        OAuth2AuthorizationException ex = new OAuth2AuthorizationException(new OAuth2Error("invalid_grant"));
        handler.handle(exchange, ex).block();

        assertEquals(HttpStatus.FOUND, exchange.getResponse().getStatusCode());
        assertEquals("/oauth2/authorization/keycloak", exchange.getResponse().getHeaders().getLocation().toString());
        assertTrue(session.isExpired());
    }

    @Test
    void propagatesNonOAuth2Exceptions() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/action-manager/jobs").build()
        );
        IllegalStateException ex = new IllegalStateException("other error");

        Mono<Void> result = handler.handle(exchange, ex);
        assertThrows(IllegalStateException.class, result::block);
    }
}
