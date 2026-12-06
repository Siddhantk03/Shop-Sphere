package com.ECommerce.App.config;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

@Component
public class ApiAuthenticationEntryPoint implements AuthenticationEntryPoint {

	@Override
	public void commence(
			HttpServletRequest request,
			HttpServletResponse response,
			AuthenticationException authException) throws IOException {
		boolean hasSessionCookie = request.getCookies() != null
				&& Arrays.stream(request.getCookies())
						.map(Cookie::getName)
						.anyMatch("JSESSIONID"::equals);
		response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding("UTF-8");
		response.getWriter().write(hasSessionCookie
				? "{\"code\":\"SESSION_EXPIRED\",\"detail\":\"Your session has expired. Please sign in again.\"}"
				: "{\"code\":\"AUTHENTICATION_REQUIRED\",\"detail\":\"Please sign in to access this resource.\"}");
	}
}
