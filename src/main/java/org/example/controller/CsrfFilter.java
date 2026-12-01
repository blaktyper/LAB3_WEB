package org.example.controller;

import jakarta.enterprise.inject.spi.CDI;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.*;

import java.io.IOException;

@WebFilter("/api/*")
public class CsrfFilter implements Filter {

    @Override
    public void doFilter(
            ServletRequest servletRequest,
            ServletResponse servletResponse,
            FilterChain chain
    ) throws IOException, ServletException {

        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;

        String method = request.getMethod();

        if (!method.equals("POST")
                && !method.equals("PUT")
                && !method.equals("DELETE")) {
            chain.doFilter(request, response);
            return;
        }

        CsrfTokenBean csrfTokenBean = CDI.current()
                .select(CsrfTokenBean.class)
                .get();

        String token = request.getHeader("X-CSRF-Token");

        if (!csrfTokenBean.isValid(token)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("{\"error\":\"Недействительный CSRF-токен\"}");
            return;
        }

        chain.doFilter(request, response);
    }
}