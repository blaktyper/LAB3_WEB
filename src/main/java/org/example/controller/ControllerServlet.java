
package org.example.controller;

import jakarta.enterprise.inject.spi.CDI;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.*;

@WebServlet("/api/*")
public class ControllerServlet extends HttpServlet {

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws ServletException, IOException {

        String path = request.getPathInfo();

        if ("/csrf".equals(path)) {
            CsrfTokenBean csrfTokenBean = CDI.current()
                    .select(CsrfTokenBean.class)
                    .get();

            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write(
                    "{\"token\":\"" + csrfTokenBean.getToken() + "\"}"
            );
            return;
        }

        if ("/history".equals(path)) {
            forward(request, response, "/internal/history");
            return;
        }

        if ("/history/export".equals(path)) {
            forward(request, response, "/internal/history-export");
            return;
        }

        if ("/admin/draft".equals(path)) {
            forward(request, response, "/internal/area-admin");
            return;
        }

        response.sendError(404);
    }

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws ServletException, IOException {

        String path = request.getPathInfo();

        if ("/points".equals(path)) {
            if (!isJson(request)) {
                response.sendError(415);
                return;
            }

            forward(request, response, "/internal/area-check");
            return;
        }

        if ("/admin/publish".equals(path)) {
            forward(request, response, "/internal/area-admin");
            return;
        }

        response.sendError(404);
    }

    @Override
    protected void doPut(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws ServletException, IOException {

        if ("/admin/draft".equals(request.getPathInfo())) {
            if (!isJson(request)) {
                response.sendError(415);
                return;
            }

            forward(request, response, "/internal/area-admin");
            return;
        }

        response.sendError(404);
    }

    private boolean isJson(HttpServletRequest request) {
        String contentType = request.getContentType();
        return contentType != null
                && contentType.toLowerCase().startsWith("application/json");
    }

    private void forward(
            HttpServletRequest request,
            HttpServletResponse response,
            String path
    ) throws ServletException, IOException {

        request.setAttribute("internalApiRequest", true);
        request.getRequestDispatcher(path).forward(request, response);
    }
}
