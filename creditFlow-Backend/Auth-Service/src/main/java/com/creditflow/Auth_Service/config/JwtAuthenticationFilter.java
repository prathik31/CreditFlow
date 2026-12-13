package com.creditflow.Auth_Service.config;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.creditflow.Auth_Service.service.JwtService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

@Autowired
JwtService jwtService;

@Override
protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain)
        throws ServletException, IOException {

    // Step 1: Read Authorization header
    String authHeader = request.getHeader("Authorization");

    // Step 2: Continue if no Bearer token is present
    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
        filterChain.doFilter(request, response);
        return;
    }

    // Step 3: Extract token
    String token = authHeader.substring(7);

    try {
        // Step 4: Extract username from the token
        String username = jwtService.extractUsername(token);

        // Step 5: Authenticate if not already authenticated
        if (username != null
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            
            String role = jwtService.extractRole(token);
            
            UserDetails userDetails = User
                    .withUsername(username)
                    .password("")
                    .authorities("ROLE_" + role.replace("ROLE_", ""))
                    .build();

            if (jwtService.isTokenValid(token, username)) {

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                userDetails,
                                null,
                                userDetails.getAuthorities());

                authentication.setDetails(
                        new WebAuthenticationDetailsSource()
                                .buildDetails(request));

                SecurityContextHolder.getContext()
                        .setAuthentication(authentication);
            }
        }

    } catch (io.jsonwebtoken.JwtException
            | IllegalArgumentException exception) {

        SecurityContextHolder.clearContext();

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.getWriter().write(
                "{\"error\":\"Invalid or expired token\"}");
        return;
    }

    // Step 6: Continue the request
    filterChain.doFilter(request, response);
}

}
