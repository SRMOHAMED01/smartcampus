package ma.ensa.smartcampus.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.dto.ApiError;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import java.io.IOException;
import ma.ensa.smartcampus.repositories.UserRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;

@Configuration
@RequiredArgsConstructor
public class SecurityConfig {
    private final ObjectMapper mapper;
    private final UserRepository users;

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(11);
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http) throws Exception {
        return http
                .headers(headers -> headers.contentSecurityPolicy(csp -> csp.policyDirectives(
                        "default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; "
                        + "img-src 'self' data: blob:; font-src 'self' data:; object-src 'none'; "
                        + "base-uri 'self'; frame-ancestors 'none'; form-action 'self'")))
                .addFilterBefore((request, response, chain) -> {
                    var req = (jakarta.servlet.http.HttpServletRequest) request;
                    var auth = SecurityContextHolder.getContext().getAuthentication();
                    if (auth != null && auth.getPrincipal() instanceof CampusPrincipal user
                            && !users.existsByIdAndActiveTrueAndSessionVersionAndRole(
                                    user.getId(), user.getSessionVersion(), user.getRole())) {
                        new SecurityContextLogoutHandler().logout(req, (HttpServletResponse) response, auth);
                        if ("GET".equals(req.getMethod()) && (req.getServletPath().equals("/api/v1/session")
                                || req.getServletPath().equals("/api/v1/session/bootstrap"))) {
                            chain.doFilter(request, response);
                            return;
                        }
                        if (req.getServletPath().startsWith("/api/") || req.getServletPath().startsWith("/swagger")
                                || req.getServletPath().startsWith("/v3/")) {
                            error((HttpServletResponse) response, 401, "Session expirée.");
                            return;
                        }
                    }
                    chain.doFilter(request, response);
                }, AnonymousAuthenticationFilter.class)
                .requestCache(cache -> cache.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/v1/csrf").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/session", "/api/v1/session/bootstrap")
                            .hasAnyRole("ANONYMOUS", "ETUDIANT", "PROFESSEUR", "ADMINISTRATEUR")
                        .requestMatchers(HttpMethod.GET, "/api/v1/absences").hasRole("ETUDIANT")
                        .requestMatchers(HttpMethod.POST, "/api/v1/absences/justifications").hasRole("ETUDIANT")
                        .requestMatchers("/api/v1/materials/**").hasAnyRole("ETUDIANT", "PROFESSEUR")
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**",
                                "/v3/api-docs.yaml", "/api/v1/admin/**", "/admin/**").hasRole("ADMINISTRATEUR")
                        .requestMatchers(HttpMethod.POST, "/api/v1/attendance/**", "/api/v1/grades", "/api/v1/grades/**")
                            .hasRole("PROFESSEUR")
                        .requestMatchers(HttpMethod.GET, "/api/v1/rooms").hasAnyRole("ETUDIANT", "PROFESSEUR", "ADMINISTRATEUR")
                        .requestMatchers("/api/v1/rooms", "/api/v1/rooms/**").denyAll()
                        .requestMatchers("/api/v1/bookings/**").hasAnyRole("ETUDIANT", "PROFESSEUR")
                        .requestMatchers("/api/v1/grades").hasAnyRole("ETUDIANT", "PROFESSEUR")
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().permitAll())
                .formLogin(login -> login.loginPage("/campus").loginProcessingUrl("/login")
                        .usernameParameter("email")
                        .successHandler((req, res, auth) -> {
                            String role = req.getParameter("role");
                            if (role != null && !((CampusPrincipal) auth.getPrincipal()).getRole().name().equals(role)) {
                                new SecurityContextLogoutHandler().logout(req, res, auth);
                                error(res, 403, "Sélectionnez l’espace associé à votre compte.");
                                return;
                            }
                            res.setStatus(204);
                        })
                        .failureHandler((req, res, ex) -> {
                            if (ex instanceof AuthenticationServiceException) {
                                error(res, 503, "Service indisponible.");
                            } else {
                                error(res, 401, "Adresse universitaire ou mot de passe incorrect.");
                            }
                        }))
                .logout(logout -> logout.logoutUrl("/logout")
                        .logoutSuccessHandler((req, res, auth) -> res.setStatus(204)))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((req, res, ex) -> {
                            if (req.getServletPath().startsWith("/dashboard/")) res.sendRedirect("/login");
                            else error(res, 401, "Connexion requise.");
                        })
                        .accessDeniedHandler((req, res, ex) -> {
                            if (req.getServletPath().startsWith("/dashboard/")) res.sendRedirect("/login");
                            else error(res, 403, "Accès refusé.");
                        }))
                .build();
    }

    private void error(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        mapper.writeValue(response.getOutputStream(), new ApiError(status, message));
    }
}
