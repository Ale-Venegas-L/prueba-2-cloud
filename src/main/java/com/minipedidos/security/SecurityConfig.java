package com.minipedidos.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http.authorizeHttpRequests(auth -> auth

                .requestMatchers("/setup/admin")
                .permitAll()

                .requestMatchers("/recovery/admin")
                .permitAll()

                .requestMatchers(
                        HttpMethod.GET,
                        "/api/admin/kafka/**")
                .hasAnyRole("ADMIN", "ESTUDIANTE")

                .requestMatchers(
                        HttpMethod.POST,
                        "/api/admin/kafka/**")
                .hasRole("ADMIN")

                .requestMatchers(
                        HttpMethod.PUT,
                        "/api/admin/kafka/**")
                .hasRole("ADMIN")

                .requestMatchers(
                        HttpMethod.PATCH,
                        "/api/admin/kafka/**")
                .hasRole("ADMIN")

                .requestMatchers(
                        HttpMethod.DELETE,
                        "/api/admin/kafka/**")
                .hasRole("ADMIN")

                .requestMatchers(
                        "/api/admin/usuarios/**")
                .hasRole("ADMIN")

                .requestMatchers("/admin/**")
                .authenticated()

                .anyRequest()
                .permitAll());

        http.formLogin(form -> form

                .defaultSuccessUrl("/admin/index.html", true)

                .permitAll());

        http.csrf(csrf -> csrf
        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse()));

        http.logout(logout -> logout

                .logoutSuccessUrl("/login")

                .permitAll());

        return http.build();
    }
}
