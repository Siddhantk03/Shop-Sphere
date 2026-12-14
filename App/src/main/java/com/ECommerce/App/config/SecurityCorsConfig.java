package com.ECommerce.App.config;

import com.ECommerce.App.modules.security.JwtAuthenticationFilter;
import com.ECommerce.App.modules.security.RateLimitFilter;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

@Configuration
public class SecurityCorsConfig {

	@Bean
	SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			SecurityContextRepository securityContextRepository,
			CsrfTokenRepository csrfTokenRepository,
			SessionAuthenticationStrategy sessionAuthenticationStrategy,
			ApiAuthenticationEntryPoint authenticationEntryPoint,
			ApiAccessDeniedHandler accessDeniedHandler,
			AdminAuthorizationManager adminAuthorizationManager,
			JwtAuthenticationFilter jwtAuthenticationFilter,
			RateLimitFilter rateLimitFilter) throws Exception {
		return http
				.cors(org.springframework.security.config.Customizer.withDefaults())
				.headers(headers -> headers
						.frameOptions(frame -> frame.deny())
						.contentTypeOptions(org.springframework.security.config.Customizer.withDefaults())
						.referrerPolicy(referrer -> referrer
								.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN)))
				.csrf(csrf -> csrf
						.csrfTokenRepository(csrfTokenRepository)
						.csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
						.ignoringRequestMatchers(request -> {
							String auth = request.getHeader("Authorization");
							return auth != null && auth.startsWith("Bearer ");
						}))
				.securityContext(securityContext -> securityContext
						.securityContextRepository(securityContextRepository)
						.requireExplicitSave(true))
				.sessionManagement(session -> session
						.sessionAuthenticationStrategy(sessionAuthenticationStrategy))
				.exceptionHandling(exception -> exception
						.authenticationEntryPoint(authenticationEntryPoint)
						.accessDeniedHandler(accessDeniedHandler))
				.authorizeHttpRequests(authorize -> authorize
						.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
						.requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()
						.requestMatchers(HttpMethod.HEAD, "/actuator/health").permitAll()
						.requestMatchers("/api/admin/**").access(adminAuthorizationManager)
						.requestMatchers(
								HttpMethod.GET,
								"/api/products",
								"/api/products/**",
								"/api/categories",
								"/api/categories/**",
								"/api/auth/csrf",
								"/api/auth/captcha",
								"/api/chat/history")
						.permitAll()
						.requestMatchers(
								HttpMethod.POST,
								"/api/auth/send-otp",
								"/api/auth/register",
								"/api/auth/register/otp",
								"/api/auth/register/verify",
								"/api/auth/login",
								"/api/auth/refresh",
								"/api/auth/password-reset-requests",
								"/api/auth/password-resets",
								"/api/chat",
								"/api/chat/stream")
						.permitAll()
						.requestMatchers(HttpMethod.DELETE, "/api/chat/history").permitAll()
						.requestMatchers(
								HttpMethod.POST,
								"/api/products",
								"/api/products/**",
								"/api/categories",
								"/api/categories/**")
						.access(adminAuthorizationManager)
						.requestMatchers(
								HttpMethod.PUT,
								"/api/products/**",
								"/api/categories/**")
						.access(adminAuthorizationManager)
						.requestMatchers(
								HttpMethod.DELETE,
								"/api/products/**",
								"/api/categories/**")
						.access(adminAuthorizationManager)
						.anyRequest().authenticated())
				.formLogin(AbstractHttpConfigurer::disable)
				.httpBasic(AbstractHttpConfigurer::disable)
				.logout(logout -> logout
						.logoutUrl("/api/auth/logout")
						.logoutSuccessHandler((request, response, authentication) -> response.setStatus(204))
						.invalidateHttpSession(true)
						.clearAuthentication(true)
						.deleteCookies("JSESSIONID"))
				.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
				.addFilterBefore(rateLimitFilter, JwtAuthenticationFilter.class)
				.build();
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder(12);
	}

	@Bean
	AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
		return configuration.getAuthenticationManager();
	}

	@Bean
	CsrfTokenRepository csrfTokenRepository() {
		CookieCsrfTokenRepository repository = new CookieCsrfTokenRepository();
		repository.setHeaderName("X-CSRF-TOKEN");
		return repository;
	}

	@Bean
	SecurityContextRepository securityContextRepository() {
		return new HttpSessionSecurityContextRepository();
	}

	@Bean
	SessionAuthenticationStrategy sessionAuthenticationStrategy(CsrfTokenRepository csrfTokenRepository) {
		return new CompositeSessionAuthenticationStrategy(List.of(
				new ChangeSessionIdAuthenticationStrategy(),
				new CsrfAuthenticationStrategy(csrfTokenRepository)));
	}
}
