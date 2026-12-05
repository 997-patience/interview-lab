package com.example.knowledge.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/** 校验模型设置接口的本机 Host 和 Origin。 */
@Component
class ModelSettingsRequestGuard {
    private final Set<String> allowedOrigins;

    ModelSettingsRequestGuard(
            @Value("${app.model-settings-allowed-origins:http://127.0.0.1:5173,http://localhost:5173}") String allowedOrigins) {
        this.allowedOrigins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim).filter(value -> !value.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }

    void requireLocalRequest(HttpServletRequest request) {
        try {
            String header = request.getHeader("Host");
            URI hostUri = URI.create("http://" + header);
            if (header == null || hostUri.getUserInfo() != null || hostUri.getRawPath() == null
                    || !hostUri.getRawPath().isEmpty() || hostUri.getRawQuery() != null
                    || hostUri.getRawFragment() != null || !isLocal(hostUri.getHost())) {
                throw denied();
            }
            String origin = request.getHeader("Origin");
            if (origin != null) {
                URI parsed = URI.create(origin);
                if (!("http".equalsIgnoreCase(parsed.getScheme()) || "https".equalsIgnoreCase(parsed.getScheme()))
                        || parsed.getUserInfo() != null || parsed.getRawQuery() != null || parsed.getRawFragment() != null
                        || (parsed.getRawPath() != null && !parsed.getRawPath().isEmpty()) || !isLocal(parsed.getHost())
                        || !(allowedOrigins.contains(origin) || parsed.getPort() == request.getLocalPort())) {
                    throw denied();
                }
            }
        } catch (IllegalArgumentException e) {
            throw denied();
        }
    }

    private boolean isLocal(String host) {
        return host != null && (host.equalsIgnoreCase("localhost") || host.equals("127.0.0.1")
                || host.equals("::1") || host.equals("[::1]"));
    }

    private ResponseStatusException denied() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "仅允许从本机页面修改模型设置");
    }
}
