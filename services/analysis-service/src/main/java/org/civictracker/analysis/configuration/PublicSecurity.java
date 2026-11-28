package org.civictracker.analysis.configuration;

import org.civictracker.analysis.web.ReadProblems;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

/**
 * The public page reads under {@code /api/v1} need no identity and accept only GET on the named
 * routes. They create no session or cookie, so CSRF protection has nothing to protect. Any other
 * public path or method is 404. Remote callers need HTTPS, as for the internal routes.
 */
@Configuration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class PublicSecurity {
  @Bean
  @Order(1)
  SecurityFilterChain publicReadChain(HttpSecurity http) throws Exception {
    http.securityMatcher("/api/v1/**")
        .addFilterBefore(new InternalTransportFilter(), AuthorizationFilter.class)
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .requestCache(cache -> cache.disable())
        .csrf(csrf -> csrf.disable())
        .authorizeHttpRequests(access ->
            access
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/v1/collection",
                    "/api/v1/issues",
                    "/api/v1/issues/*",
                    "/api/v1/meetings",
                    "/api/v1/meetings/*",
                    "/api/v1/records/*")
                .permitAll()
                .anyRequest()
                .denyAll())
        .exceptionHandling(errors ->
            errors
                .authenticationEntryPoint((request, response, error) ->
                    ReadProblems.write(response, 404, "NOT_FOUND"))
                .accessDeniedHandler((request, response, error) ->
                    ReadProblems.write(response, 404, "NOT_FOUND")));
    return http.build();
  }
}
