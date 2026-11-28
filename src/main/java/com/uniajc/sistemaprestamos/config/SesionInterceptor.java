
package com.uniajc.sistemaprestamos.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class SesionInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler) throws Exception {

        HttpSession session = request.getSession(false);

        // 1. Verificar que el usuario haya iniciado sesión
        if (session == null || session.getAttribute("idUsuario") == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return false;
        }

        // 2. Obtener el rol
        String rol = (String) session.getAttribute("rolUsuario");

        if (rol == null || rol.isBlank()) {
            response.sendRedirect(request.getContextPath() + "/login");
            return false;
        }

        rol = rol.trim().toUpperCase();

        // 3. Obtener ruta y método
        String ruta = request.getRequestURI()
                .substring(request.getContextPath().length());

        String metodo = request.getMethod();

        // 4. ADMIN puede acceder a todo
        if (rol.equals("ADMIN")) {
            return true;
        }

        // 5. ENCARGADO
        if (rol.equals("ENCARGADO")) {

            if (ruta.equals("/")
                    || ruta.equals("/menu-usuario")
                    || ruta.equals("/equipos")) {
                return true;
            }

            if (ruta.equals("/solicitudes/pendientes/vista")
                    || (ruta.equals("/solicitudes/pendientes")
                    && metodo.equals("GET"))) {
                return true;
            }

            if (ruta.startsWith("/decisiones/")
                    && metodo.equals("POST")) {
                return true;
            }

            if (ruta.equals("/gestion-prestamos")
                    || ruta.startsWith("/api/prestamos/")) {
                return true;
            }

            if (metodo.equals("GET")
                    && (ruta.startsWith("/api/equipos")
                    || ruta.startsWith("/api/categorias"))) {

                if (ruta.contains("/auditoria")) {
                    return false;
                }

                return true;
            }

            return accesoDenegado(response);
        }

        // 6. SOLICITANTE
        if (rol.equals("SOLICITANTE")) {

            if (ruta.equals("/")
                    || ruta.equals("/menu-usuario")
                    || ruta.equals("/equipos")) {
                return true;
            }

            if (ruta.equals("/solicitudes/nueva")
                    || ruta.equals("/solicitudes/mis-solicitudes")
                    || ruta.equals("/solicitudes/crear")
                    || ruta.equals("/solicitudes/cancelar")) {
                return true;
            }

            if (ruta.equals("/solicitudes")
                    && metodo.equals("POST")) {
                return true;
            }

            // Consultar únicamente sus propias solicitudes
            if (ruta.startsWith("/solicitudes/usuario/")
                    && metodo.equals("GET")) {

                String idSolicitante = ruta.substring(
                        "/solicitudes/usuario/".length());

                String idSesion = String.valueOf(
                        session.getAttribute("idUsuario"));

                if (idSolicitante.equals(idSesion)) {
                    return true;
                }

                return accesoDenegado(response);
            }

            // Cancelar únicamente sus propias solicitudes
            if (ruta.matches("/solicitudes/\\d+/usuario/\\d+")
                    && metodo.equals("DELETE")) {

                String[] partes = ruta.split("/");
                String idSolicitante = partes[4];

                String idSesion = String.valueOf(
                        session.getAttribute("idUsuario"));

                if (idSolicitante.equals(idSesion)) {
                    return true;
                }

                return accesoDenegado(response);
            }

            if (metodo.equals("GET")
                    && (ruta.startsWith("/api/equipos")
                    || ruta.startsWith("/api/categorias"))) {

                if (ruta.contains("/auditoria")) {
                    return false;
                }

                return true;
            }

            return accesoDenegado(response);
        }

        return accesoDenegado(response);
    }

    private boolean accesoDenegado(
            HttpServletResponse response) throws Exception {

        response.sendError(
                HttpServletResponse.SC_FORBIDDEN,
                "No tienes permisos para acceder a esta sección.");

        return false;
    }
}
