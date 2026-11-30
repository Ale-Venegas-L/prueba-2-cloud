package com.minipedidos.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filtroSeguridad(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(autorizacion -> autorizacion
                        .requestMatchers("/", "/index.html", "/style.css", "/script.js",
                                "/css/**", "/js/**", "/favicon.ico", "/error", "/login")
                        .permitAll()
                        .requestMatchers("/api/admin/kafka/**", "/admin", "/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/pedidos/**").permitAll()
                        .anyRequest().authenticated())
                .formLogin(Customizer.withDefaults())
                .logout(Customizer.withDefaults())
                .csrf(csrf -> csrf
                        .ignoringRequestMatchers("/api/pedidos/**"));
        return http.build();
    }

    @Bean
    public PasswordEncoder codificadorContrasenas() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService usuarios(
            PasswordEncoder codificador,
            @Value("${app.security.admin.username:admin}") String usuarioAdmin,
            @Value("${app.security.admin.password:admin123}") String claveAdmin) {
        UserDetails admin = User.withUsername(usuarioAdmin)
                .password(codificador.encode(claveAdmin))
                .roles("ADMIN")
                .build();
        return new InMemoryUserDetailsManager(admin);
    }
}
