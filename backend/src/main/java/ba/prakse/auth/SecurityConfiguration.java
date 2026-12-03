package ba.prakse.auth;

import java.util.Arrays;
import java.util.List;

import jakarta.validation.Validator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.ExceptionTranslationFilter;
import org.springframework.security.web.csrf.CsrfLogoutHandler;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.jdbc.core.simple.JdbcClient;

// Ovdje podešavam prijavu, odjavu, sesije, CSRF i pristup API rutama po ulozi.
@Configuration
@EnableWebSecurity
public class SecurityConfiguration {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    AuthenticationProvider authenticationProvider(
            JdbcClient jdbcClient,
            PasswordEncoder passwordEncoder,
            Validator validator
    ) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(new AccountUserDetailsService(jdbcClient));
        provider.setPasswordEncoder(passwordEncoder);
        provider.setHideUserNotFoundExceptions(true);
        return new CredentialValidationAuthenticationProvider(provider, validator);
    }

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            AuthenticationProvider authenticationProvider,
            JsonApiResponseWriter responseWriter,
            AuthResponseService authResponseService,
            JdbcClient jdbcClient,
            CorsConfigurationSource corsConfigurationSource,
            @Value("${server.servlet.session.cookie.secure:false}") boolean secureCookie
    ) throws Exception {
        CookieCsrfTokenRepository csrfTokenRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrfTokenRepository.setCookiePath("/");

        AuthenticationSuccessHandler successHandler = (request, response, authentication) ->
                responseWriter.write(response, HttpStatus.OK.value(), authResponseService.from(authentication));
        AuthenticationFailureHandler failureHandler = (request, response, exception) ->
                responseWriter.write(response, HttpStatus.UNAUTHORIZED.value(),
                        new SessionAccountValidationFilter.ErrorResponse("Authentication failed"));
        AuthenticationEntryPoint entryPoint = (request, response, exception) ->
                responseWriter.write(response, HttpStatus.UNAUTHORIZED.value(),
                        new SessionAccountValidationFilter.ErrorResponse("Authentication required"));
        AccessDeniedHandler accessDeniedHandler = (request, response, exception) ->
                responseWriter.write(response, HttpStatus.FORBIDDEN.value(),
                        new SessionAccountValidationFilter.ErrorResponse("Access denied"));
        LogoutSuccessHandler logoutSuccessHandler = (request, response, authentication) ->
                responseWriter.write(response, HttpStatus.OK.value(), new LogoutResponse(true));

        http
                .csrf(csrf -> csrf.csrfTokenRepository(csrfTokenRepository))
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .httpBasic(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .authenticationProvider(authenticationProvider)
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                        .sessionFixation(fixation -> fixation.migrateSession()))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/error", "/api/status", "/api/rss", "/api/auth/csrf", "/api/auth/login", "/api/auth/logout").permitAll()
                        .requestMatchers("/api/faculty/**").hasRole(AccountRole.FACULTY.name())
                        .requestMatchers("/api/company/**").hasRole(AccountRole.COMPANY.name())
                        .requestMatchers("/api/student/**").hasRole(AccountRole.STUDENT.name())
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().denyAll())
                .formLogin(formLogin -> formLogin
                        .loginProcessingUrl("/api/auth/login")
                        .successHandler(successHandler)
                        .failureHandler(failureHandler)
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .addLogoutHandler(new CsrfLogoutHandler(csrfTokenRepository))
                        .deleteCookies("PRAKSE_API_SESSION")
                        .logoutSuccessHandler(logoutSuccessHandler))
                .addFilterBefore(
                        new SessionAccountValidationFilter(jdbcClient, responseWriter, secureCookie),
                        ExceptionTranslationFilter.class);

        return http.build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${app.security.cors.allowed-origins}") String configuredOrigins
    ) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Arrays.stream(configuredOrigins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList());
        configuration.setAllowCredentials(true);
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Content-Type", "X-XSRF-TOKEN"));
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    public record LogoutResponse(boolean loggedOut) {
    }
}
