package ru.ifmo.is.backend.security;

import jakarta.json.Json;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import ru.ifmo.is.backend.service.AccountService.Identity;

import java.io.IOException;
import java.net.URI;

@WebFilter(urlPatterns = {"/api/*", "/ws/*"})
public class SessionAuthFilter implements Filter {
    public static final String IDENTITY_ATTRIBUTE = "lab2.identity";

    public static Identity identity(HttpSession session) {
        try {
            return session == null ? null : (Identity) session.getAttribute(IDENTITY_ATTRIBUTE);
        } catch (IllegalStateException expired) {
            return null;
        }
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        var http = (HttpServletRequest) request;
        var result = (HttpServletResponse) response;
        result.setHeader("Cache-Control", "no-store");

        String path = http.getRequestURI().substring(http.getContextPath().length());
        boolean safeRead = "GET".equals(http.getMethod()) || "HEAD".equals(http.getMethod());
        String origin = http.getHeader("Origin");
        if ((!safeRead || path.startsWith("/ws/")) && origin != null && !sameOrigin(http, origin)) {
            reject(result, 403, "Запрос с другого сайта отклонён");
            return;
        }

        boolean publicAuth = "POST".equals(http.getMethod())
                && ("/api/auth/login".equals(path) || "/api/auth/register".equals(path));
        if (!publicAuth && identity(http.getSession(false)) == null) {
            reject(result, 401, "Войдите в систему");
            return;
        }

        chain.doFilter(request, response);
    }

    private boolean sameOrigin(HttpServletRequest request, String origin) {
        try {
            URI expected = URI.create(request.getRequestURL().toString());
            URI actual = URI.create(origin);
            return expected.getScheme().equalsIgnoreCase(actual.getScheme())
                    && expected.getHost().equalsIgnoreCase(actual.getHost())
                    && port(expected) == port(actual);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private int port(URI uri) {
        return uri.getPort() != -1 ? uri.getPort() : "https".equalsIgnoreCase(uri.getScheme()) ? 443 : 80;
    }

    private void reject(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(Json.createObjectBuilder().add("message", message).build().toString());
    }
}
