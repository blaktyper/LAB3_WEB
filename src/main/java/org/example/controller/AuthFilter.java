package org.example.controller;

import jakarta.enterprise.inject.spi.CDI;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebFilter(urlPatterns = {
        "/index.xhtml",
        "/api/*",
        "/internal/*"
})
public class AuthFilter implements Filter {

    @Override
    public void doFilter(
            ServletRequest servletRequest,
            ServletResponse servletResponse,
            FilterChain chain
    ) throws IOException, ServletException {

        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;

        AuthBean authBean = CDI.current()
                .select(AuthBean.class)
                .get();

        if (!authBean.isAuthenticated()) {
            if (request.getRequestURI().contains("/api/")) {
                response.sendError(
                        HttpServletResponse.SC_UNAUTHORIZED,
                        "Необходимо войти в аккаунт"
                );
            } else {
                response.sendRedirect(
                        request.getContextPath() + "/login.xhtml"
                );
            }

            return;
        }

        chain.doFilter(request, response);
    }
}