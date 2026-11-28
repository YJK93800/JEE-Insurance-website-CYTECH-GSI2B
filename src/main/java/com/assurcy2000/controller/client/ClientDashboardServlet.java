package com.assurcy2000.controller.client;

import com.assurcy2000.controller.BaseServlet;
import com.assurcy2000.service.ClientDashboardService;
import com.assurcy2000.util.Views;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet("/client/dashboard")
public class ClientDashboardServlet extends BaseServlet {

    private final ClientDashboardService service = new ClientDashboardService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // Record lu tel quel par la JSP (EL 6, Tomcat 11) : ${dashboard.lastClaim}…
        req.setAttribute("dashboard", service.forClient(user(req)));
        render(req, resp, Views.CLIENT_DASHBOARD);
    }
}
