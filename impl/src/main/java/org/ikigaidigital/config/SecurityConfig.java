package org.ikigaidigital.config;

import lombok.RequiredArgsConstructor;
import org.ikigaidigital.config.security.RestAccessDeniedHandler;
import org.ikigaidigital.config.security.RestAuthenticationEntryPoint;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private static final String VIEWER_USERNAME = "viewer";
    private static final String VIEWER_PASSWORD = "viewer";
    private static final String OPERATOR_USERNAME = "operator";
    private static final String OPERATOR_PASSWORD = "operator";

    private final RestAuthenticationEntryPoint authenticationEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
                .csrf(AbstractHttpConfigurer::disable)

                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .authorizeHttpRequests(requests -> requests
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**",
                                "/actuator/health/liveness", "/actuator/health/readiness").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/time-deposits").hasRole("VIEWER")
                        .requestMatchers(HttpMethod.POST, "/api/time-deposits/update-balances").hasRole("OPERATOR")
                        .requestMatchers("/actuator/prometheus", "/actuator/health/**").hasRole("OPERATOR")
                        .anyRequest().authenticated())

                .httpBasic(Customizer.withDefaults())

                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler));

        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {

        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(PasswordEncoder passwordEncoder) {

        UserDetails viewer = User
                .withUsername(VIEWER_USERNAME)
                .password(passwordEncoder.encode(VIEWER_PASSWORD))
                .roles("VIEWER")
                .build();
        UserDetails operator = User
                .withUsername(OPERATOR_USERNAME)
                .password(passwordEncoder.encode(OPERATOR_PASSWORD))
                .roles("VIEWER", "OPERATOR")
                .build();

        return new InMemoryUserDetailsManager(viewer, operator);
    }
}
