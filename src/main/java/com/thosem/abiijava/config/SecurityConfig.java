package com.thosem.abiijava.config;

import com.thosem.abiijava.security.RoleBasedAuthenticationSuccessHandler;
import com.thosem.abiijava.security.LoginFailureHandler;
import com.thosem.abiijava.security.AuthenticationThrottleFilter;
import com.thosem.abiijava.security.AbsoluteSessionLifetimeFilter;
import com.thosem.abiijava.security.MfaEnforcementFilter;
import com.thosem.abiijava.security.StudentOAuth2UserService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.access.expression.WebExpressionAuthorizationManager;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            RoleBasedAuthenticationSuccessHandler authenticationSuccessHandler,
            LoginFailureHandler loginFailureHandler,
            StudentOAuth2UserService studentOAuth2UserService,
            ObjectProvider<ClientRegistrationRepository> clientRegistrationRepository,
            AuthenticationThrottleFilter authenticationThrottleFilter,
            AbsoluteSessionLifetimeFilter absoluteSessionLifetimeFilter,
            MfaEnforcementFilter mfaEnforcementFilter
    ) throws Exception {

        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/",
                                "/register",
                                "/become-instructor",
                                "/become-instructor/**",
                                "/courses",
                                "/courses/**",
                                "/account-setup",
                                "/login",
                                "/oauth2/**",
                                "/login/oauth2/**",
                                "/forgot-password",
                                "/reset-password",
                                "/mfa/challenge",
                                "/css/**",
                                "/js/**",
                                "/images/**",
                                "/uploads/**",
                                "/webjars/**",
                                "/error",
                                "/error/**"
                        ).permitAll()
                        .requestMatchers("/verify/**").authenticated()
                        .requestMatchers("/password/initial-change").authenticated()
                        .requestMatchers("/student/**").access(new WebExpressionAuthorizationManager(
                                "hasAnyRole('STUDENT','INSTRUCTOR','ADMIN','ROOT') and hasAuthority('ACCOUNT_ACTIVE')"))
                        .requestMatchers("/instructor/**").access(new WebExpressionAuthorizationManager(
                                "hasAnyRole('INSTRUCTOR','ADMIN','ROOT') and hasAuthority('ACCOUNT_ACTIVE')"))
                        .requestMatchers("/admin/**").access(new WebExpressionAuthorizationManager(
                                "hasAnyRole('ADMIN','ROOT') and hasAuthority('ACCOUNT_ACTIVE')"))
                        .requestMatchers("/root/**").access(new WebExpressionAuthorizationManager(
                                "hasRole('ROOT') and hasAuthority('ACCOUNT_ACTIVE')"))
                        .anyRequest().hasAuthority("ACCOUNT_ACTIVE")
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .usernameParameter("email")
                        .passwordParameter("password")
                        .successHandler(authenticationSuccessHandler)
                        .failureHandler(loginFailureHandler)
                        .permitAll()
                );

        if (clientRegistrationRepository.getIfAvailable() != null) {
            http.oauth2Login(oauth2 -> oauth2
                    .loginPage("/login")
                    .userInfoEndpoint(userInfo -> userInfo.userService(studentOAuth2UserService))
                    .successHandler(authenticationSuccessHandler)
                    .failureUrl("/login?oauth2Error")
                    .permitAll()
            );
        }

        http
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll()
                )
                .sessionManagement(session -> session
                        .sessionFixation(fixation -> fixation.changeSessionId())
                        .maximumSessions(1)
                        .maxSessionsPreventsLogin(false)
                        .expiredUrl("/login?expired")
                        .sessionRegistry(sessionRegistry())
                )
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp.policyDirectives(
                                "default-src 'self'; " +
                                "script-src 'self' https://cdn.jsdelivr.net https://unpkg.com; " +
                                "style-src 'self' 'unsafe-inline' https://cdn.jsdelivr.net https://fonts.googleapis.com; " +
                                "font-src 'self' https://cdn.jsdelivr.net https://fonts.gstatic.com; " +
                                "img-src 'self' data: blob:; object-src 'none'; base-uri 'self'; " +
                                "frame-ancestors 'none'; form-action 'self'"
                        ))
                        .permissionsPolicyHeader(policy -> policy.policy(
                                "camera=(), microphone=(), geolocation=(), payment=()"
                        ))
                )
                .exceptionHandling(exceptions -> exceptions
                        .accessDeniedHandler((request, response, denied) -> {
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            request.getRequestDispatcher("/error/403").forward(request, response);
                        })
                )
                .addFilterBefore(authenticationThrottleFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(absoluteSessionLifetimeFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(mfaEnforcementFilter, AbsoluteSessionLifetimeFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    @Bean
    public static HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }
}
