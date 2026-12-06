package com.ECommerce.App.modules.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

	private static final long WINDOW_MILLIS = 60_000L;

	private final boolean enabled;
	private final int requestsPerMinute;
	private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();

	public RateLimitFilter(
			@Value("${app.security.rate-limit.enabled:true}") boolean enabled,
			@Value("${app.security.rate-limit.requests-per-minute:60}") int requestsPerMinute) {
		this.enabled = enabled;
		this.requestsPerMinute = Math.max(5, requestsPerMinute);
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		if (!enabled) {
			return true;
		}
		String path = request.getRequestURI();
		return !(path.startsWith("/api/auth/") || path.startsWith("/api/chat"));
	}

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		String clientIp = resolveClientIp(request);
		long now = Instant.now().toEpochMilli();
		WindowCounter counter = counters.compute(clientIp, (key, existing) -> {
			if (existing == null || now - existing.windowStartMs >= WINDOW_MILLIS) {
				return new WindowCounter(now, new AtomicInteger(1));
			}
			existing.count.incrementAndGet();
			return existing;
		});

		if (counter.count.get() > requestsPerMinute) {
			response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
			response.setContentType(MediaType.APPLICATION_JSON_VALUE);
			response.getWriter().write("{\"status\":429,\"code\":\"RATE_LIMIT_EXCEEDED\",\"detail\":\"Too many requests. Please try again in a minute.\"}");
			return;
		}

		filterChain.doFilter(request, response);
	}

	private String resolveClientIp(HttpServletRequest request) {
		String forwarded = request.getHeader("X-Forwarded-For");
		if (forwarded != null && !forwarded.isBlank()) {
			return forwarded.split(",")[0].trim();
		}
		return request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
	}

	private record WindowCounter(long windowStartMs, AtomicInteger count) {
	}
}
