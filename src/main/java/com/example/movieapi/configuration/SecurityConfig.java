package com.example.movieapi.configuration;

import com.example.movieapi.exception.CustomAuthenticationFailureHandler;
import com.example.movieapi.filters.CsrfLoggingFilter;
import com.example.movieapi.service.CustomOidcUserService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.csrf.CsrfFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // Custom OAuth2 Authorization Request Resolver (for Google login)
    @Bean
    public OAuth2AuthorizationRequestResolver authorizationRequestResolver(
            ClientRegistrationRepository clientRegistrationRepository) {
        DefaultOAuth2AuthorizationRequestResolver resolver =
                new DefaultOAuth2AuthorizationRequestResolver(clientRegistrationRepository, "/oauth2/authorization");

        resolver.setAuthorizationRequestCustomizer(customizer ->
                customizer.additionalParameters(params -> {
                    params.put("access_type", "offline");
                })
        );
        return resolver;
    }

    // Using this so I can show custom errors when authentication fails
    @Bean
    public AuthenticationFailureHandler authenticationFailureHandler() {
        return new CustomAuthenticationFailureHandler();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, OAuth2AuthorizationRequestResolver resolver, CustomOidcUserService oidcUserService) throws Exception {
        return http
                .httpBasic(Customizer.withDefaults())
                .addFilterAfter(new CsrfLoggingFilter(), CsrfFilter.class)

                .formLogin(form -> form
                        .loginPage("/auth/login")
                        .loginProcessingUrl("/auth/login")
                        .failureHandler(authenticationFailureHandler())
                        .permitAll()
                )

                .oauth2Login(oauth -> oauth
                        .authorizationEndpoint(auth -> auth
                                .authorizationRequestResolver(resolver)
                        )
                        .userInfoEndpoint(userInfo -> userInfo.oidcUserService(oidcUserService))
                        .failureHandler(authenticationFailureHandler())
                )

                .logout(logout -> logout
                        .logoutSuccessUrl("/")
                        .permitAll()
                )

                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                        .requestMatchers("/users/**").hasRole("USER")
                        .requestMatchers(
                                "/auth/**",
                                "/webjars/**",
                                "/",
                                "/trending/**",
                                "/nowPlaying/**",
                                "/upcoming/**",
                                "/register/**",
                                "/privacy-policy",
                                "/error",
                                "/favicon.ico",
                                "/tailwind.css",
                                "/images/**",
                                "/js/**"
                        )
                                .permitAll()
                                .anyRequest()
                                .authenticated()
                        )

                .build();

    }
}
