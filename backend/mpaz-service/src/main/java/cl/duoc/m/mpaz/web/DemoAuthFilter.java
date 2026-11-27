package cl.duoc.m.mpaz.web;

import cl.duoc.m.mpaz.config.DemoAccounts;
import cl.duoc.m.mpaz.config.DemoAccounts.Actor;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Component
public class DemoAuthFilter extends OncePerRequestFilter {
    public static final String ACTOR = "mpazActor";
    private static final List<String> PROTECTED_PATHS =
            List.of("/api/works", "/api/submissions", "/api/photos");

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return PROTECTED_PATHS.stream().noneMatch(prefix -> path.equals(prefix) || path.startsWith(prefix + "/"));
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain
    ) throws ServletException, IOException {
        Actor actor = DemoAccounts.authenticate(request.getHeader(HttpHeaders.AUTHORIZATION));
        if (actor == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"MPAZ local\", charset=\"UTF-8\"");
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write("{\"message\":\"Ingresa con una cuenta de demostración válida\"}");
            return;
        }
        request.setAttribute(ACTOR, actor);
        chain.doFilter(request, response);
    }
}
