package com.banque.security.config;

import com.banque.security.service.CustomUserDetailsService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Configuration centrale de la sécurité HTTP.
 *
 * Règles d'accès (RBAC) :
 *  - /api/auth/**                       -> public (login, inscription externe)
 *  - /api/admin/**                      -> ADMIN uniquement
 *  - GET /api/security/swagger/**       -> tout profil authentifié (lecture seule, ex : USER_BA)
 *  - /api/security/**                   -> ADMIN, USER_SECURITY (écriture incluse)
 *  - /api/ba/**                         -> ADMIN, USER_BA
 *  - /api/external/mybiat/**            -> EXTERNAL_MYBIAT
 *  - /api/external/sap/**               -> EXTERNAL_SAP
 *  - /api/external/t24/**               -> EXTERNAL_T24
 *  - /api/apis/**                       -> tout profil authentifié (lecture)
 *      Mutations protégées par @PreAuthorize dans ApiController :
 *        POST  .../envoyer-revue, /publier, /deprecier, /retirer  -> ADMIN
 *        PATCH .../revue-securite                                 -> ADMIN, USER_SECURITY
 *  - tout le reste                      -> authentifié
 *
 * @EnableMethodSecurity active @PreAuthorize sur les méthodes des contrôleurs
 * pour un contrôle plus fin que les règles HTTP ci-dessous.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> {})
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                // IMPORTANT : cette règle GET doit être déclarée AVANT la règle
                // restrictive /api/security/** ci-dessous (Spring Security retient
                // la première règle qui matche). Elle permet à USER_BA de voir la
                // checklist Swagger (lecture seule) dans son propre tableau, sans
                // lui donner le droit de la modifier (PUT reste réservé plus bas).
                .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/security/swagger", "/api/security/swagger/**")
                    .authenticated()
                .requestMatchers("/api/security/**").hasAnyRole("ADMIN", "USER_SECURITY")
                .requestMatchers("/api/ba/**").hasAnyRole("ADMIN", "USER_BA")
                .requestMatchers("/api/external/mybiat/**").hasRole("EXTERNAL_MYBIAT")
                .requestMatchers("/api/external/sap/**").hasRole("EXTERNAL_SAP")
                .requestMatchers("/api/external/t24/**").hasRole("EXTERNAL_T24")
                // Catalogue d'APIs : lecture ouverte à tout profil authentifié,
                // les vues scoped par rôle sont filtrées côté service (ApiGovernanceService)
                .requestMatchers("/api/apis/**").authenticated()
                // Catalogue API Products (concept WSO2 natif) : vue par défaut
                // pour tous les rôles, lecture seule, filtrée en service si besoin
                .requestMatchers("/api/api-products/**").authenticated()
                .anyRequest().authenticated()
            )
            .authenticationProvider(authenticationProvider())
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
            .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()));

        return http.build();
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }
}
