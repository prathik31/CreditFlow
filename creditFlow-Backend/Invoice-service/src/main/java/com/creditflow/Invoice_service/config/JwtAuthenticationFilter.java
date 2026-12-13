package com.creditflow.Invoice_service.config;

import java.io.IOException;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public record AuthenticatedUser(Long id, String username) {
    }

    @Autowired
    private JwtService jwtService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            Claims claims = jwtService.extractAllClaims(authorization.substring(7));
            String username = claims.getSubject();
            String role = claims.get("role", String.class);
            if (username != null && role != null
                    && SecurityContextHolder.getContext().getAuthentication() == null) {
                Object userIdClaim = claims.get("userId");
                if (!(userIdClaim instanceof Number)) {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType("application/json");
                    response.getWriter().write("{\"error\":\"JWT does not contain numeric userId claim\"}");
                    return;
                }
                Long userId = ((Number) userIdClaim).longValue();
                String normalizedRole = role.startsWith("ROLE_") ? role : "ROLE_" + role;
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                new AuthenticatedUser(userId, username),
                                null,
                                List.of(new SimpleGrantedAuthority(normalizedRole)));
                SecurityContextHolder.getContext().setAuthentication(authentication);
                System.out.println("Username: " + username);
System.out.println("Role from JWT: " + role);
System.out.println("Granted Authorities: " +
        authentication.getAuthorities());
            }
        } catch (Exception exception) {
            SecurityContextHolder.clearContext();
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Invalid or expired token\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }
}
