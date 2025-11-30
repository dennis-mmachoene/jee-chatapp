package com.enterprise.chat.servlet;

import com.enterprise.chat.dto.UserDTO;
import com.enterprise.chat.ejb.FriendServiceBean;
import com.enterprise.chat.entity.FriendRequest;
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
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

@WebServlet(urlPatterns = {
    "/api/friends/request",
    "/api/friends/requests",
    "/api/friends/accept/*",
    "/api/friends/reject/*",
    "/api/friends"
})
public class FriendServlet extends HttpServlet {
    
    @EJB
    private FriendServiceBean friendService;
    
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
        
        Long userId = (Long) session.getAttribute("userId");
        String path = request.getServletPath();
        
        try {
            if (path.endsWith("/requests")) {
                handleGetRequests(response, userId);
            } else if (path.equals("/api/friends")) {
                handleGetFriends(response, userId);
            }
        } catch (Exception e) {
            sendErrorResponse(response, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        }
    }
    
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "Not authenticated");
            return;
        }
        
        Long userId = (Long) session.getAttribute("userId");
        String path = request.getServletPath();
        
        try {
            if (path.endsWith("/request")) {
                handleSendRequest(request, response, userId);
            } else if (path.contains("/accept/")) {
                handleAcceptRequest(request, response, userId);
            } else if (path.contains("/reject/")) {
                handleRejectRequest(request, response, userId);
            }
        } catch (Exception e) {
            sendErrorResponse(response, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        }
    }
    
    private void handleSendRequest(HttpServletRequest request, HttpServletResponse response,
                                  Long userId) throws IOException {
        
        JSONObject json = readRequestBody(request);
        String recipientEmail = json.optString("recipientEmail");
        
        FriendRequest friendRequest = friendService.sendFriendRequest(userId, recipientEmail);
        
        JSONObject responseJson = new JSONObject();
        responseJson.put("success", true);
        responseJson.put("message", "Friend request sent");
        responseJson.put("requestId", friendRequest.getId());
        
        sendJsonResponse(response, HttpServletResponse.SC_OK, responseJson);
    }
    
    private void handleAcceptRequest(HttpServletRequest request, HttpServletResponse response,
                                    Long userId) throws IOException {
        
        Long requestId = extractIdFromPath(request.getPathInfo());
        friendService.acceptFriendRequest(requestId, userId);
        
        JSONObject responseJson = new JSONObject();
        responseJson.put("success", true);
        responseJson.put("message", "Friend request accepted");
        
        sendJsonResponse(response, HttpServletResponse.SC_OK, responseJson);
    }
    
    private void handleRejectRequest(HttpServletRequest request, HttpServletResponse response,
                                    Long userId) throws IOException {
        
        Long requestId = extractIdFromPath(request.getPathInfo());
        friendService.rejectFriendRequest(requestId, userId);
        
        JSONObject responseJson = new JSONObject();
        responseJson.put("success", true);
        responseJson.put("message", "Friend request rejected");
        
        sendJsonResponse(response, HttpServletResponse.SC_OK, responseJson);
    }
    
    private void handleGetRequests(HttpServletResponse response, Long userId) throws IOException {
        List<FriendRequest> requests = friendService.getPendingRequests(userId);
        
        JSONArray requestsArray = new JSONArray();
        for (FriendRequest req : requests) {
            JSONObject reqJson = new JSONObject();
            reqJson.put("id", req.getId());
            reqJson.put("senderName", req.getSender().getFullName());
            reqJson.put("senderEmail", req.getSender().getEmail());
            reqJson.put("createdAt", req.getCreatedAt().getTime());
            requestsArray.put(reqJson);
        }
        
        JSONObject responseJson = new JSONObject();
        responseJson.put("success", true);
        responseJson.put("requests", requestsArray);
        
        sendJsonResponse(response, HttpServletResponse.SC_OK, responseJson);
    }
    
    private void handleGetFriends(HttpServletResponse response, Long userId) throws IOException {
        List<User> friends = friendService.getFriends(userId);
        
        JSONArray friendsArray = new JSONArray();
        for (User friend : friends) {
            UserDTO userDTO = new UserDTO(friend);
            JSONObject friendJson = new JSONObject();
            friendJson.put("id", userDTO.getId());
            friendJson.put("email", userDTO.getEmail());
            friendJson.put("fullName", userDTO.getFullName());
            friendsArray.put(friendJson);
        }
        
        JSONObject responseJson = new JSONObject();
        responseJson.put("success", true);
        responseJson.put("friends", friendsArray);
        
        sendJsonResponse(response, HttpServletResponse.SC_OK, responseJson);
    }
    
    private Long extractIdFromPath(String pathInfo) {
        if (pathInfo == null || pathInfo.length() <= 1) {
            throw new IllegalArgumentException("Invalid request ID");
        }
        return Long.parseLong(pathInfo.substring(1));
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