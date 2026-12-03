package com.tricore.crmtoyota.security;

import com.tricore.crmtoyota.domain.entity.Tenant;
import com.tricore.crmtoyota.domain.enums.TenantStatus;
import com.tricore.crmtoyota.repository.TenantRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final TenantRepository tenantRepository;

    public JwtAuthenticationFilter(JwtService jwtService, TenantRepository tenantRepository) {
        this.jwtService = jwtService;
        this.tenantRepository = tenantRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        try {
            String header = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (header != null && header.startsWith("Bearer ")) {
                String token = header.substring(7);
                try {
                    Claims claims = jwtService.parseClaims(token);
                    String username = claims.getSubject();
                    String role = claims.get("role", String.class);
                    Number tenantNum = claims.get("tenantId", Number.class);
                    Long tenantId = tenantNum != null ? tenantNum.longValue() : null;

                    if (username != null && role != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                        if (!"SUPER_ADMIN".equals(role)) {
                            if (tenantId == null) {
                                writeForbidden(response, "Token sin contexto de taller válido.");
                                return;
                            }
                            Tenant tenant = tenantRepository.findById(tenantId).orElse(null);
                            if (tenant == null || tenant.getStatus() == TenantStatus.SUSPENDIDO) {
                                writeForbidden(response, "La suscripción de este taller está suspendida. Contacte a Soporte TI.");
                                return;
                            }
                            TenantContext.setTenantId(tenantId);
                        }

                        var auth = new UsernamePasswordAuthenticationToken(
                                username,
                                null,
                                List.of(new SimpleGrantedAuthority("ROLE_" + role))
                        );
                        SecurityContextHolder.getContext().setAuthentication(auth);
                    }
                } catch (JwtException | IllegalArgumentException ignored) {
                    SecurityContextHolder.clearContext();
                    TenantContext.clear();
                }
            }
            filterChain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }

    private void writeForbidden(HttpServletResponse response, String message) throws IOException {
        SecurityContextHolder.clearContext();
        TenantContext.clear();
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"title\":\"Acceso suspendido\",\"status\":403,\"detail\":\"" + message + "\"}");
    }
}
