package controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import service.SimulationLabService;
import util.SecurityUtil;

import java.io.IOException;

/**
 * Admin-only Fraud Simulation Laboratory executing strictly isolated test scenarios.
 */
@WebServlet(name = "SimulationLabServlet", urlPatterns = {"/admin/simulation"})
public class SimulationLabServlet extends HttpServlet {

    private final SimulationLabService simulationService = new SimulationLabService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || !"ADMIN".equals(session.getAttribute("role"))) {
            resp.sendRedirect(req.getContextPath() + "/login?msg=admin_required");
            return;
        }
        req.getRequestDispatcher("/admin-simulation.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || !"ADMIN".equals(session.getAttribute("role"))) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        if (!SecurityUtil.validateRequestCsrf(req)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid or missing CSRF security token.");
            return;
        }

        String scenario = req.getParameter("scenario");
        String engine = req.getParameter("engineName");

        try {
            SimulationLabService.IsolatedSimulationResult result =
                    simulationService.runIsolatedScenario(scenario, engine);
            req.setAttribute("simResult", result);
            req.setAttribute("selectedScenario", scenario);
            req.setAttribute("selectedEngine", engine);
        } catch (Exception e) {
            req.setAttribute("errorMessage", "Simulation failed: " + e.getMessage());
        }

        req.getRequestDispatcher("/admin-simulation.jsp").forward(req, resp);
    }
}
