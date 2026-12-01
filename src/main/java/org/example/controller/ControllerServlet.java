package org.example.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet("/api/*")
public class ControllerServlet extends HttpServlet {

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws ServletException, IOException {

        String path = request.getPathInfo();

        if ("/points".equals(path)) {
            String contentType = request.getContentType();

            if (contentType == null
                    || !contentType.toLowerCase().startsWith("application/json")) {
                response.sendError(
                        HttpServletResponse.SC_UNSUPPORTED_MEDIA_TYPE
                );
                return;
            }

            request.setAttribute("internalApiRequest", true);

            request.getRequestDispatcher("/internal/area-check")
                    .forward(request, response);

            return;
        }

        response.sendError(HttpServletResponse.SC_NOT_FOUND);
    }

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws ServletException, IOException {

        String path = request.getPathInfo();

        if ("/history/export".equals(path)) {
            request.setAttribute("internalApiRequest", true);

            request.getRequestDispatcher("/internal/history-export")
                    .forward(request, response);

            return;
        }

        response.sendError(HttpServletResponse.SC_NOT_FOUND);
    }
}