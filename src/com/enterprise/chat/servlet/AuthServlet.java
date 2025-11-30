package com.enterprise.chat.servlet;

import com.enterprise.chat.dto.UserDTO;
import com.enterprise.chat.ejb.UserServiceBean;
import com.enterprise.chat.entity.User;

import javax.ejb.EJB;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import org.json.JSONObject;

@WebServlet(urlPatterns = {"/api/auth/register", "/api/auth/login", "/api/auth/logout"})
public class AuthServlet extends HttpServlet {
    
    @EJB
    private UserServiceBean userService;
    
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        
        String path = request.getServletPath();
        
        try {
            if (path.endsWith("/register")) {
                handleRegister(request, response);
            } else if (path.endsWith("/login")) {
                handleLogin(request, response);
            } else if (path.endsWith("/logout")) {
                handleLogout(request, response);
            }
        } catch (Exception e) {
            sendErrorResponse(response, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        }
    }
    
    private void handleRegister(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        
        JSONObject json = readRequestBody(request);
        
        String email = json.optString("email");
        String password = json.optString("password");
        String fullName = json.optString("fullName");
        
        User user = userService.registerUser(email, password, fullName);
        UserDTO userDTO = new UserDTO(user);
        
        JSONObject responseJson = new JSONObject();
        responseJson.put("success", true);
        responseJson.put("message", "User registered successfully");
        responseJson.put("user", convertUserToJson(userDTO));
        
        sendJsonResponse(response, HttpServletResponse.SC_CREATED, responseJson);
    }
    
    private void handleLogin(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        
        JSONObject json = readRequestBody(request);
        
        String email = json.optString("email");
        String password = json.optString("password");
        
        User user = userService.authenticateUser(email, password);
        UserDTO userDTO = new UserDTO(user);
        
        HttpSession session = request.getSession(true);
        session.setAttribute("userId", user.getId());
        session.setAttribute("userEmail", user.getEmail());
        
        JSONObject responseJson = new JSONObject();
        responseJson.put("success", true);
        responseJson.put("message", "Login successful");
        responseJson.put("user", convertUserToJson(userDTO));
        
        sendJsonResponse(response, HttpServletResponse.SC_OK, responseJson);
    }
    
    private void handleLogout(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        
        JSONObject responseJson = new JSONObject();
        responseJson.put("success", true);
        responseJson.put("message", "Logout successful");
        
        sendJsonResponse(response, HttpServletResponse.SC_OK, responseJson);
    }
    
    private JSONObject readRequestBody(HttpServletRequest request) throws IOException {
        StringBuilder buffer = new StringBuilder();
        BufferedReader reader = request.getReader();
        String line;
        while ((line = reader.readLine()) != null) {
            buffer.append(line);
        }
        return new JSONObject(buffer.toString());
    }
    
    private JSONObject convertUserToJson(UserDTO user) {
        JSONObject json = new JSONObject();
        json.put("id", user.getId());
        json.put("email", user.getEmail());
        json.put("fullName", user.getFullName());
        json.put("createdAt", user.getCreatedAt() != null ? user.getCreatedAt().getTime() : null);
        json.put("lastLogin", user.getLastLogin() != null ? user.getLastLogin().getTime() : null);
        return json;
    }
    
    private void sendJsonResponse(HttpServletResponse response, int status, JSONObject json)
            throws IOException {
        response.setStatus(status);
        PrintWriter out = response.getWriter();
        out.print(json.toString());
        out.flush();
    }
    
    private void sendErrorResponse(HttpServletResponse response, int status, String message)
            throws IOException {
        JSONObject json = new JSONObject();
        json.put("success", false);
        json.put("error", message);
        sendJsonResponse(response, status, json);
    }
}