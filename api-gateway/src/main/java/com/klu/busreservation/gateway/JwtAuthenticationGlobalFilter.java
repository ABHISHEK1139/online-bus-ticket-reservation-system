package com.klu.busreservation.gateway;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

/**
 * Validates the Bearer JWT on every non-public path before routing.
 *
 * Public (no token needed): /api/auth/** (any method) and read-only
 * GET /api/buses/**, /api/operators/**, /api/routes/**, /api/schedules/**,
 * plus the gateway's own /actuator/health.
 *
 * On success the caller's identity is forwarded to the downstream service as
 * X-User-Id / X-User-Email / X-User-Role headers (services still re-validate
 * the JWT themselves). On failure: 401 with the uniform error JSON shape
 * {timestamp,status,error,message,path}.
 *
 * The gateway deliberately does not use the servlet-based `common` module;
 * tokens are parsed directly with jjwt using the same secret/claims.
 */
@Component
public class JwtAuthenticationGlobalFilter implements GlobalFilter, Ordered {

    private static final List<String> PUBLIC_GET_PREFIXES = List.of(
            "/api/buses", "/api/operators", "/api/routes", "/api/schedules");

    private final SecretKey key;

    public JwtAuthenticationGlobalFilter(
            @Value("${app.jwt.secret:dev-only-secret-key-change-me-32chars-minimum!!}") String secret) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        if (isPublic(request.getMethod(), path)) {
            return chain.filter(exchange);
        }

        String header = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith("Bearer ")) {
            return unauthorized(exchange, "Missing or invalid Authorization header");
        }

        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(header.substring(7))
                    .getPayload();

            Number userId = claims.get("userId", Number.class);
            ServerHttpRequest mutated = request.mutate()
                    .header("X-User-Id", userId == null ? "" : String.valueOf(userId.longValue()))
                    .header("X-User-Email", claims.getSubject() == null ? "" : claims.getSubject())
                    .header("X-User-Role", claims.get("role", String.class) == null
                            ? "" : claims.get("role", String.class))
                    .build();
            return chain.filter(exchange.mutate().request(mutated).build());
        } catch (Exception e) {
            return unauthorized(exchange, "Invalid or expired token");
        }
    }

    private boolean isPublic(HttpMethod method, String path) {
        // CORS preflight requests carry no Authorization header.
        if (method == HttpMethod.OPTIONS) {
            return true;
        }
        if (path.startsWith("/api/auth/") || path.equals("/api/auth")) {
            return true;
        }
        if (path.startsWith("/actuator/health")) {
            return true;
        }
        if (method == HttpMethod.GET) {
            for (String prefix : PUBLIC_GET_PREFIXES) {
                if (path.equals(prefix) || path.startsWith(prefix + "/")) {
                    return true;
                }
            }
        }
        return false;
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"timestamp\":\"" + Instant.now() + "\",\"status\":401,"
                + "\"error\":\"Unauthorized\",\"message\":\"" + message + "\","
                + "\"path\":\"" + exchange.getRequest().getURI().getPath() + "\"}";
        DataBuffer buffer = response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return -1;
    }
}
