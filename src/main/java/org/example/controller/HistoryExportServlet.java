package org.example.controller;

import jakarta.enterprise.inject.spi.CDI;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.entity.CheckResult;
import org.example.service.HistoryService;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

@WebServlet("/internal/history-export")
public class HistoryExportServlet extends HttpServlet {

    @Inject
    private HistoryService historyService;

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws ServletException, IOException {

        if (!Boolean.TRUE.equals(request.getAttribute("internalApiRequest"))) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        AuthBean authBean = CDI.current()
                .select(AuthBean.class)
                .get();

        if (!authBean.isAuthenticated()) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        List<CheckResult> results = historyService.findByUserId(
                authBean.getUserId()
        );

        response.setContentType("text/csv");
        response.setCharacterEncoding("UTF-8");
        response.setHeader(
                "Content-Disposition",
                "attachment; filename=\"history.csv\""
        );

        PrintWriter writer = response.getWriter();

        writer.write('\uFEFF');
        writer.println("id,x,y,r,hit,created_at");

        for (CheckResult result : results) {
            writer.print(result.getId());
            writer.print(",");
            writer.print(result.getX());
            writer.print(",");
            writer.print(result.getY());
            writer.print(",");
            writer.print(result.getR());
            writer.print(",");
            writer.print(result.isHit());
            writer.print(",");
            writer.println(result.getCreatedAt());
        }

        writer.flush();
    }
}