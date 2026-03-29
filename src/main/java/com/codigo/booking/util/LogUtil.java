package com.codigo.booking.util;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.stream.Collectors;

/**
 * Logging filter for all API requests and responses.
 * Logs request details, response details, and execution time.
 */
@Component
@RequiredArgsConstructor
public class LogUtil extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(LogUtil.class);
    private static final String[] EXCLUDED_PATHS = {
            "/swagger-ui",
            "/v3/api-docs",
            "/swagger-resources",
            "/webjars"
    };

    @Value("${logfilter.api.enabled:true}")
    private boolean apiLoggingEnabled;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        // Skip logging for swagger/documentation endpoints
        if (shouldExclude(request.getRequestURI())) {
            filterChain.doFilter(request, response);
            return;
        }

        // Skip if API logging is disabled
        if (!apiLoggingEnabled) {
            filterChain.doFilter(request, response);
            return;
        }

        // Wrap request and response to capture content
        ContentCachingRequestWrapper wrappedRequest = new ContentCachingRequestWrapper(request);
        ContentCachingResponseWrapper wrappedResponse = new ContentCachingResponseWrapper(response);

        long startTime = System.currentTimeMillis();

        try {
            // Log incoming request
            logIncomingRequest(wrappedRequest);

            // Process the request
            filterChain.doFilter(wrappedRequest, wrappedResponse);

            // Calculate execution time
            long executionTime = System.currentTimeMillis() - startTime;

            // Log outgoing response
            logOutgoingResponse(wrappedRequest, wrappedResponse, executionTime);

        } finally {
            // Copy response content back to the original response
            wrappedResponse.copyBodyToResponse();
        }
    }

    /**
     * Log incoming HTTP request details
     */
    private void logIncomingRequest(ContentCachingRequestWrapper request) {
        try {
            String method = request.getMethod();
            String uri = request.getRequestURI();
            String queryString = request.getQueryString();
            String clientIp = getClientIp(request);
            String userAgent = request.getHeader("User-Agent");
            String contentType = request.getContentType();

            logger.info(">>> INCOMING REQUEST <<<");
            logger.info("Method: {} | URI: {}", method, uri);

            if (queryString != null && !queryString.isEmpty()) {
                logger.info("Query Params: {}", queryString);
            }

            logger.info("Client IP: {} | User-Agent: {}", clientIp, userAgent);

            // Log request headers
            logRequestHeaders(request);

            // Log request body if present
            if (isLoggableContentType(contentType)) {
                String requestBody = getRequestBody(request);
                if (requestBody != null && !requestBody.isEmpty()) {
                    logger.debug("Request Body: {}", requestBody);
                }
            }

            logger.info("=====================");

        } catch (Exception e) {
            logger.error("Error logging incoming request", e);
        }
    }

    /**
     * Log outgoing HTTP response details
     */
    private void logOutgoingResponse(ContentCachingRequestWrapper request,
            ContentCachingResponseWrapper response,
            long executionTime) {
        try {
            int status = response.getStatus();
            String method = request.getMethod();
            String uri = request.getRequestURI();
            String contentType = response.getContentType();

            logger.info("<<< OUTGOING RESPONSE <<<");
            logger.info("Method: {} | URI: {} | Status: {}", method, uri, status);
            logger.info("Content-Type: {} | Execution Time: {}ms", contentType, executionTime);

            // Log response headers
            logResponseHeaders(response);

            // Log response body if present
            if (isLoggableContentType(contentType)) {
                String responseBody = getResponseBody(response);
                if (responseBody != null && !responseBody.isEmpty()) {
                    logger.debug("Response Body: {}", responseBody);
                }
            }

            logger.info("=====================");

        } catch (Exception e) {
            logger.error("Error logging outgoing response", e);
        }
    }

    /**
     * Log request headers
     */
    private void logRequestHeaders(HttpServletRequest request) {
        Enumeration<String> headerNames = request.getHeaderNames();
        if (headerNames != null && headerNames.hasMoreElements()) {
            String headers = Collections.list(headerNames)
                    .stream()
                    .filter(h -> !h.equalsIgnoreCase("authorization")) // Don't log auth tokens
                    .map(h -> h + ": " + request.getHeader(h))
                    .collect(Collectors.joining(" | "));

            if (!headers.isEmpty()) {
                logger.debug("Request Headers: {}", headers);
            }
        }
    }

    /**
     * Log response headers
     */
    private void logResponseHeaders(HttpServletResponse response) {
        String headers = response.getHeaderNames()
                .stream()
                .filter(h -> !h.equalsIgnoreCase("authorization"))
                .map(h -> h + ": " + response.getHeader(h))
                .collect(Collectors.joining(" | "));

        if (!headers.isEmpty()) {
            logger.debug("Response Headers: {}", headers);
        }
    }

    /**
     * Get request body content
     */
    private String getRequestBody(ContentCachingRequestWrapper request) {
        byte[] content = request.getContentAsByteArray();
        if (content.length == 0) {
            return null;
        }
        return new String(content);
    }

    /**
     * Get response body content
     */
    private String getResponseBody(ContentCachingResponseWrapper response) {
        byte[] content = response.getContentAsByteArray();
        if (content.length == 0) {
            return null;
        }
        return new String(content);
    }

    /**
     * Get client IP address
     */
    private String getClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0];
        }
        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }
        return request.getRemoteAddr();
    }

    /**
     * Check if content type is loggable (JSON, XML, text)
     */
    private boolean isLoggableContentType(String contentType) {
        if (contentType == null) {
            return false;
        }
        return contentType.contains("application/json")
                || contentType.contains("application/xml")
                || contentType.contains("text/plain")
                || contentType.contains("text/html");
    }

    /**
     * Check if request URI should be excluded from logging
     */
    private boolean shouldExclude(String uri) {
        for (String excluded : EXCLUDED_PATHS) {
            if (uri.startsWith(excluded)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return shouldExclude(request.getRequestURI());
    }
}
