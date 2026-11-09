package edu.bluemoon.apartments.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AdminRoleAccessInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler) throws Exception {

        HttpSession session = request.getSession(false);

        if (session == null
                || !(session.getAttribute("userId") instanceof Number)) {
            response.sendRedirect(request.getContextPath() + "/admin/login");
            return false;
        }

        Object roleValue = session.getAttribute("userRole");
        String role = roleValue == null ? "" : roleValue.toString();

        if ("super_admin".equalsIgnoreCase(role)) {
            return true;
        }

        if ("admin".equalsIgnoreCase(role)
                && isAllowedAdministratorPath(request.getServletPath())) {
            return true;
        }

        if ("admin".equalsIgnoreCase(role)) {
            response.sendRedirect(
                    request.getContextPath() + "/administrator?accessDenied=1");
        } else {
            response.sendRedirect(request.getContextPath() + "/login");
        }

        return false;
    }

    private boolean isAllowedAdministratorPath(String path) {
        return isPathOrChild(path, "/admin/maintenance")
                || isPathOrChild(path, "/admin/announcements")
                || isPathOrChild(path, "/admin/community-news");
    }

    private boolean isPathOrChild(String path, String allowedPath) {
        return path.equals(allowedPath) || path.startsWith(allowedPath + "/");
    }
}