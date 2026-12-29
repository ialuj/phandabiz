package com.phandabiz.phandabiz_api.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.phandabiz.phandabiz_api.auth.JwtAuthFilter;

import lombok.RequiredArgsConstructor;

@Configuration
public class SecurityConfig {

	@Autowired
    private JwtAuthFilter jwtAuthFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
            .cors(Customizer.withDefaults())
            .csrf(csrf -> csrf.disable())
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // Rotas públicas
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/videos/feed", "/api/products/**", "/api/stores/**").permitAll()

                // Rotas exclusivas para MERCHANT
                .requestMatchers("/api/videos/upload-url", "/api/videos/*/confirm", "/api/videos/my").hasRole("MERCHANT")
                .requestMatchers(HttpMethod.POST, "/api/products").hasRole("MERCHANT")
                .requestMatchers(HttpMethod.GET, "/api/products/my", "/api/orders/store").hasRole("MERCHANT")

                // Rotas autenticadas (USER ou MERCHANT)
                .requestMatchers(HttpMethod.POST, "/api/stores", "/api/orders").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/orders/my").authenticated()
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
            .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}

