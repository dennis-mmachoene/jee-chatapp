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
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

@WebServlet(urlPatterns = {"/api/users/search", "/api/users/profile"})
public class UserServlet extends HttpServlet {
    
    @EJB
    private UserServiceBean userService;
    
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "Not authenticated");
            return;
        }
        
        String path = request.getServletPath();
        
        try {
            if (path.endsWith("/search")) {
                handleSearch(request, response);
            } else if (path.endsWith("/profile")) {
                handleGetProfile(request, response, session);
            }
        } catch (Exception e) {
            sendErrorResponse(response, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        }
    }
    
    private void handleSearch(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        
        String email = request.getParameter("email");
        
        if (email == null || email.trim().isEmpty()) {
            sendErrorResponse(response, HttpServletResponse.SC_BAD_REQUEST, "Email parameter required");
            return;
        }
        
        List<User> users = userService.searchUsersByEmail(email);
        
        JSONArray usersArray = new JSONArray();
        for (User user : users) {
            UserDTO userDTO = new UserDTO(user);
            usersArray.put(convertUserToJson(userDTO));
        }
        
        JSONObject responseJson = new JSONObject();
        responseJson.put("success", true);
        responseJson.put("users", usersArray);
        
        sendJsonResponse(response, HttpServletResponse.SC_OK, responseJson);
    }
    
    private void handleGetProfile(HttpServletRequest request, HttpServletResponse response,
                                 HttpSession session) throws IOException {
        
        Long userId = (Long) session.getAttribute("userId");
        User user = userService.findUserById(userId);
        
        if (user == null) {
            sendErrorResponse(response, HttpServletResponse.SC_NOT_FOUND, "User not found");
            return;
        }
        
        UserDTO userDTO = new UserDTO(user);
        
        JSONObject responseJson = new JSONObject();
        responseJson.put("success", true);
        responseJson.put("user", convertUserToJson(userDTO));
        
        sendJsonResponse(response, HttpServletResponse.SC_OK, responseJson);
    }
    
    private JSONObject convertUserToJson(UserDTO user) {
        JSONObject json = new JSONObject();
        json.put("id", user.getId());
        json.put("email", user.getEmail());
        json.put("fullName", user.getFullName());
        json.put("createdAt", user.getCreatedAt() != null ? user.getCreatedAt().getTime() : null);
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