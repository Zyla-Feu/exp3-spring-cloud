package com.eleme.gateway.filter;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.PathContainer;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

import reactor.core.publisher.Mono;

@Component
public class TrafficControlFilter implements GlobalFilter, Ordered {
    private static final PathPatternParser PATH_PATTERN_PARSER = new PathPatternParser();
    private static final List<PathPattern> EXEMPT_PATTERNS = List.of(
            PATH_PATTERN_PARSER.parse("/fallback"),
            PATH_PATTERN_PARSER.parse("/actuator/health"),
            PATH_PATTERN_PARSER.parse("/actuator/info"));
    private static final int MAX_REQUESTS_PER_SECOND = 20;

    private final AtomicLong windowStart = new AtomicLong(Instant.now().toEpochMilli());
    private final AtomicInteger requestCounter = new AtomicInteger();

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (HttpMethod.OPTIONS.equals(exchange.getRequest().getMethod())) {
            return chain.filter(exchange);
        }
        PathContainer path = exchange.getRequest().getPath().pathWithinApplication();
        if (EXEMPT_PATTERNS.stream().anyMatch(pattern -> pattern.matches(path))) {
            return chain.filter(exchange);
        }
        if (shouldReject()) {
            exchange.getResponse().setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
            exchange.getResponse().getHeaders().set(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
            exchange.getResponse().getHeaders().set(HttpHeaders.RETRY_AFTER, "1");
            byte[] bytes = "{\"code\":429,\"message\":\"too many requests\",\"data\":null}"
                    .getBytes(StandardCharsets.UTF_8);
            return exchange.getResponse().writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(bytes)));
        }
        return chain.filter(exchange);
    }

    private synchronized boolean shouldReject() {
        long now = Instant.now().toEpochMilli();
        if (now - windowStart.get() >= 1_000L) {
            windowStart.set(now);
            requestCounter.set(0);
        }
        return requestCounter.incrementAndGet() > MAX_REQUESTS_PER_SECOND;
    }

    @Override
    public int getOrder() {
        return -50;
    }
}
