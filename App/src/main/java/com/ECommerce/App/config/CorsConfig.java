package com.ECommerce.App.config;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class CorsConfig {

	private final List<String> allowedOrigins;

	public CorsConfig(
			@Value("${app.cors.allowed-origins}") String allowedOrigins,
			@Value("${app.frontend-url:}") String frontendUrl) {
		Set<String> origins = new LinkedHashSet<>();
		Arrays.stream(allowedOrigins.split(","))
				.map(String::trim)
				.map(origin -> origin.replaceAll("/+$", ""))
				.filter(origin -> !origin.isEmpty())
				.forEach(origins::add);
		if (frontendUrl != null && !frontendUrl.isBlank()) {
			origins.add(frontendUrl.trim().replaceAll("/+$", ""));
		}
		if (origins.contains("*")) {
			throw new IllegalStateException(
					"Wildcard '*' cannot be used in app.cors.allowed-origins when allowCredentials is enabled.");
		}
		this.allowedOrigins = List.copyOf(origins);
	}

	@Bean
	public CorsConfigurationSource corsConfigurationSource() {
		CorsConfiguration configuration = new CorsConfiguration();
		configuration.setAllowedOrigins(allowedOrigins);
		configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		configuration.setAllowedHeaders(List.of(
				"Authorization",
				"Content-Type",
				"Accept",
				"X-CSRF-TOKEN",
				"X-Requested-With",
				"Origin"));
		configuration.setExposedHeaders(List.of("Location"));
		configuration.setAllowCredentials(true);
		configuration.setMaxAge(3600L);

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/api/**", configuration);
		return source;
	}
}
