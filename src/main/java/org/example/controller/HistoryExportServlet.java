
package org.example.controller;

import jakarta.enterprise.inject.spi.CDI;
import jakarta.inject.Inject;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import org.example.service.HistoryService;

import java.io.IOException;
import java.io.PrintWriter;

@WebServlet("/internal/history-export")
public class HistoryExportServlet extends HttpServlet {

    @Inject
    private HistoryService historyService;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        if (!Boolean.TRUE.equals(request.getAttribute("internalApiRequest"))) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        AuthBean authBean = CDI.current().select(AuthBean.class).get();

        if (!authBean.isAuthenticated()) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        response.setContentType("text/csv");
        response.setCharacterEncoding("UTF-8");
        response.setHeader(
                "Content-Disposition",
                "attachment; filename=\"history.csv\""
        );

        PrintWriter writer = response.getWriter();
        historyService.exportCsv(authBean.getUserId(), writer);
    }
}
