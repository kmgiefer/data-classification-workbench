package com.kmgiefer.workbench.common;

import java.io.IOException;
import java.util.Locale;
import java.util.Set;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Stops other websites from using the app through the browser of the person running it. The app
 * has no login, so being reachable is all it takes to read or change data.
 */
@Component
class LocalRequestFilter extends OncePerRequestFilter {

	private static final Set<String> READ_ONLY_METHODS = Set.of("GET", "HEAD", "OPTIONS");

	private static final Set<String> OTHER_SITES = Set.of("cross-site", "same-site");

	private final Set<String> allowedHosts;

	private final HandlerExceptionResolver errors;

	LocalRequestFilter(@Value("${workbench.allowed-hosts}") Set<String> allowedHosts,
			@Qualifier("handlerExceptionResolver") HandlerExceptionResolver errors) {
		this.allowedHosts = allowedHosts;
		this.errors = errors;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		if (!allowedHosts.contains(request.getServerName().toLowerCase(Locale.ROOT))) {
			refuse(request, response, "This host name is not allowed.");
		}
		else if (!READ_ONLY_METHODS.contains(request.getMethod()) && isFromAnotherSite(request)) {
			refuse(request, response, "Changes from other websites are not allowed.");
		}
		else {
			chain.doFilter(request, response);
		}
	}

	/**
	 * Browsers set both headers themselves, so a page cannot fake them. Older ones send only Origin.
	 * Tools such as curl send neither, and are not a way for a website to get in.
	 */
	private static boolean isFromAnotherSite(HttpServletRequest request) {
		String site = request.getHeader("Sec-Fetch-Site");
		if (site != null) {
			return OTHER_SITES.contains(site);
		}
		String origin = request.getHeader("Origin");
		return origin != null && !origin.endsWith("://" + request.getHeader("Host"));
	}

	/** Exceptions thrown in a filter do not reach the exception handler, so this passes one on. */
	private void refuse(HttpServletRequest request, HttpServletResponse response, String reason) {
		errors.resolveException(request, response, null, new ForbiddenException(reason));
	}

}
