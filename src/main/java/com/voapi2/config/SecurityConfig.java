
package com.voapi2.config;

import com.voapi2.monitoring.TrafficMonitoringFilter;
import com.voapi2.security.JwtAuthenticationFilter;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

import org.springframework.http.HttpStatus;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

@Configuration
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final TrafficMonitoringFilter trafficMonitoringFilter;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter,
            TrafficMonitoringFilter trafficMonitoringFilter) {

        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.trafficMonitoringFilter = trafficMonitoringFilter;
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration)
            throws Exception {
        return configuration.getAuthenticationManager();
    }

    // Prevent Spring Boot from registering the monitoring filter
    // separately as a servlet filter.
    @Bean
    public FilterRegistrationBean<TrafficMonitoringFilter>
            trafficMonitoringFilterRegistration() {

        FilterRegistrationBean<TrafficMonitoringFilter> registration =
                new FilterRegistrationBean<>();

        registration.setFilter(trafficMonitoringFilter);
        registration.setEnabled(false);

        return registration;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
            .csrf(csrf -> csrf.disable())
            .formLogin(form -> form.disable())
            .httpBasic(basic -> basic.disable())

            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))

            .exceptionHandling(exception -> exception
                .authenticationEntryPoint(
                    new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))

            .authorizeHttpRequests(auth -> auth

                .requestMatchers(
                    "/swagger-ui.html",
                    "/swagger-ui/**",
                    "/v3/api-docs",
                    "/v3/api-docs/**",
                    "/v3/api-docs.yaml"
                ).permitAll()

                .requestMatchers(
                    "/api/health",
                    "/api/jwt/generate",
                    "/api/jwt/validate",
                    "/api/specification/analyze"
                ).permitAll()

                .requestMatchers(
                    "/dashboard",
                    "/dashboard/",
                    "/dashboard/**"
                ).permitAll()

                .anyRequest().authenticated()
            )

            // Register JWT filter first.
            .addFilterBefore(
                jwtAuthenticationFilter,
                UsernamePasswordAuthenticationFilter.class
            )

            // Monitoring wraps the JWT and authorization processing.
            .addFilterBefore(
                trafficMonitoringFilter,
                JwtAuthenticationFilter.class
            );

        return http.build();
    }

    @Bean
    public UserDetailsService userDetailsService(
            @Lazy PasswordEncoder passwordEncoder) {

        UserDetails user1 =
            org.springframework.security.core.userdetails.User
                .withUsername("user1")
                .password(passwordEncoder.encode("Pass123!"))
                .roles("USER")
                .build();

        UserDetails user2 =
            org.springframework.security.core.userdetails.User
                .withUsername("user2")
                .password(passwordEncoder.encode("Pass456!"))
                .roles("USER")
                .build();

        return new InMemoryUserDetailsManager(user1, user2);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
