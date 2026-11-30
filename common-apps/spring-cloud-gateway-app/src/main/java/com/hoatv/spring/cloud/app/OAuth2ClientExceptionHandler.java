package com.hoatv.spring.cloud.app;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebExceptionHandler;
import org.springframework.web.server.WebSession;
import reactor.core.publisher.Mono;

import java.net.URI;

/**
 * Handles OAuth2 authorization/refresh failures (e.g., expired Keycloak session)
 * by invalidating the Gateway WebSession and forcing re-authentication.
 */
@Component
@Order(-2)
public class OAuth2ClientExceptionHandler implements WebExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(OAuth2ClientExceptionHandler.class);
    private static final String LOGIN_URI = "/oauth2/authorization/keycloak";

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        if (!(ex instanceof OAuth2AuthorizationException)) {
            return Mono.error(ex);
        }

        OAuth2AuthorizationException oauthEx = (OAuth2AuthorizationException) ex;
        String path = exchange.getRequest().getPath().value();
        logger.warn("OAuth2 authorization error on path {} ({}): invalidating session",
                path, oauthEx.getError().getErrorCode());

        return exchange.getSession()
                .flatMap(WebSession::invalidate)
                .then(Mono.defer(() -> {
                    if (path.startsWith("/api/")) {
                        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                    } else {
                        exchange.getResponse().setStatusCode(HttpStatus.FOUND);
                        exchange.getResponse().getHeaders().setLocation(URI.create(LOGIN_URI));
                    }
                    return exchange.getResponse().setComplete();
                }));
    }
}
