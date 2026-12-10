
package com.voapi2.security;

import com.voapi2.model.ApiTraffic;
import com.voapi2.repository.ApiTrafficRepository;
import com.voapi2.service.ThreatDetectionService;
import com.voapi2.monitoring.TrafficMonitoringFilter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.context.annotation.Lazy;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;
    private final ApiTrafficRepository apiTrafficRepository;
    private final ThreatDetectionService threatDetectionService;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            @Lazy UserDetailsService userDetailsService,
            ApiTrafficRepository apiTrafficRepository,
            ThreatDetectionService threatDetectionService) {

        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.apiTrafficRepository = apiTrafficRepository;
        this.threatDetectionService = threatDetectionService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {

        String path = request.getServletPath();

        return path.equals("/api/health")
                || path.equals("/api/jwt/generate")
                || path.equals("/api/jwt/validate");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String authorizationHeader =
                request.getHeader("Authorization");

        if (authorizationHeader == null
                || !authorizationHeader.startsWith("Bearer ")) {

            filterChain.doFilter(request, response);
            return;
        }

        String token = authorizationHeader.substring(7).trim();

        try {

            Claims claims = jwtService.validateToken(token);
            String username = claims.getSubject();

            if (username == null || username.isBlank()) {

                recordJwtMisuse(request);

                SecurityContextHolder.clearContext();

                response.sendError(
                        HttpServletResponse.SC_UNAUTHORIZED,
                        "Invalid JWT subject");

                return;
            }

            if (SecurityContextHolder.getContext()
                    .getAuthentication() == null) {

                UserDetails userDetails =
                        userDetailsService.loadUserByUsername(username);

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                userDetails,
                                null,
                                userDetails.getAuthorities());

                authentication.setDetails(
                        new WebAuthenticationDetailsSource()
                                .buildDetails(request));

                SecurityContextHolder.getContext()
                        .setAuthentication(authentication);
            }

        } catch (JwtException
                | IllegalArgumentException
                | UsernameNotFoundException ex) {

            recordJwtMisuse(request);

            SecurityContextHolder.clearContext();

            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Invalid or expired JWT");

            return;
        }

        filterChain.doFilter(request, response);
    }

    private void recordJwtMisuse(HttpServletRequest request) {

        // Prevent duplicate recording by TrafficMonitoringFilter.
        request.setAttribute(
                TrafficMonitoringFilter.JWT_MISUSE_RECORDED_ATTRIBUTE,
                Boolean.TRUE);

        int statusCode = HttpServletResponse.SC_UNAUTHORIZED;

        String mlPrediction = "ML_UNAVAILABLE";

        try {

            String ipAddress = request.getRemoteAddr();

            LocalDateTime windowStart =
                    LocalDateTime.now().minusSeconds(60);

            long requestCount =
                    apiTrafficRepository.countByIpAddressAndTimestampAfter(
                            ipAddress, windowStart);

            int requestsPerMinute =
                    (int) Math.min(requestCount, Integer.MAX_VALUE);

            String endpoint = request.getRequestURI();
            String method = request.getMethod();

            boolean hasIdParameter =
                    endpoint.matches(".*\\d+.*")
                    || endpoint.contains("{id}");

            String authorization =
                    request.getHeader("Authorization");

            boolean hasToken =
                    authorization != null
                    && authorization.regionMatches(
                            true, 0, "Bearer ", 0, 7);

            mlPrediction =
                    threatDetectionService.predictThreatWithMl(
                            method,
                            endpoint,
                            statusCode,
                            requestsPerMinute,
                            hasIdParameter,
                            hasToken);

        } catch (RuntimeException ex) {

            logger.warn(
                    "JWT misuse ML prediction failed",
                    ex);
        }

        ApiTraffic traffic = new ApiTraffic();

        traffic.setEndpoint(request.getRequestURI());
        traffic.setIpAddress(request.getRemoteAddr());
        traffic.setMethod(request.getMethod());
        traffic.setStatusCode(statusCode);
        traffic.setResponseTime(0L);
        traffic.setThreatType("JWT_MISUSE");

        traffic.setRiskScore(
                threatDetectionService.calculateRiskScore("JWT_MISUSE"));

        traffic.setMlPrediction(mlPrediction);

        apiTrafficRepository.save(traffic);
    }
}
