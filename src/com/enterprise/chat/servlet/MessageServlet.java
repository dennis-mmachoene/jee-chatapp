package com.enterprise.chat.servlet;

import com.enterprise.chat.dto.MessageDTO;
import com.enterprise.chat.ejb.MessageServiceBean;
import com.enterprise.chat.entity.Message;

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

@WebServlet(urlPatterns = {"/api/messages/send", "/api/messages/voice", "/api/messages"})
public class MessageServlet extends HttpServlet {
    
    @EJB
    private MessageServiceBean messageService;
    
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
        
        try {
            handleGetMessages(request, response, userId);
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
            if (path.endsWith("/send")) {
                handleSendMessage(request, response, userId);
            } else if (path.endsWith("/voice")) {
                handleSendVoiceNote(request, response, userId);
            }
        } catch (Exception e) {
            sendErrorResponse(response, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        }
    }
    
    private void handleSendMessage(HttpServletRequest request, HttpServletResponse response,
                                  Long userId) throws IOException {
        
        JSONObject json = readRequestBody(request);
        
        Long recipientId = json.optLong("recipientId");
        String content = json.optString("content");
        
        Message message = messageService.sendTextMessage(userId, recipientId, content);
        MessageDTO messageDTO = new MessageDTO(message);
        
        JSONObject responseJson = new JSONObject();
        responseJson.put("success", true);
        responseJson.put("message", "Message sent successfully");
        responseJson.put("data", convertMessageToJson(messageDTO));
        
        sendJsonResponse(response, HttpServletResponse.SC_OK, responseJson);
    }
    
    private void handleSendVoiceNote(HttpServletRequest request, HttpServletResponse response,
                                    Long userId) throws IOException {
        
        JSONObject json = readRequestBody(request);
        
        Long recipientId = json.optLong("recipientId");
        String base64Audio = json.optString("audioData");
        String fileName = json.optString("fileName", "voice_note.webm");
        String mimeType = json.optString("mimeType", "audio/webm");
        long fileSize = json.optLong("fileSize");
        
        Message message = messageService.sendVoiceNote(userId, recipientId, base64Audio,
                                                      fileName, mimeType, fileSize);
        MessageDTO messageDTO = new MessageDTO(message);
        
        JSONObject responseJson = new JSONObject();
        responseJson.put("success", true);
        responseJson.put("message", "Voice note sent successfully");
        responseJson.put("data", convertMessageToJson(messageDTO));
        
        sendJsonResponse(response, HttpServletResponse.SC_OK, responseJson);
    }
    
    private void handleGetMessages(HttpServletRequest request, HttpServletResponse response,
                                  Long userId) throws IOException {
        
        String friendIdStr = request.getParameter("friendId");
        String maxResultsStr = request.getParameter("maxResults");
        
        if (friendIdStr == null) {
            sendErrorResponse(response, HttpServletResponse.SC_BAD_REQUEST, "friendId parameter required");
            return;
        }
        
        Long friendId = Long.parseLong(friendIdStr);
        int maxResults = maxResultsStr != null ? Integer.parseInt(maxResultsStr) : 50;
        
        List<Message> messages = messageService.getMessageHistory(userId, friendId, maxResults);
        
        JSONArray messagesArray = new JSONArray();
        for (Message msg : messages) {
            MessageDTO messageDTO = new MessageDTO(msg);
            messagesArray.put(convertMessageToJson(messageDTO));
        }
        
        JSONObject responseJson = new JSONObject();
        responseJson.put("success", true);
        responseJson.put("messages", messagesArray);
        
        sendJsonResponse(response, HttpServletResponse.SC_OK, responseJson);
    }
    
    private JSONObject convertMessageToJson(MessageDTO message) {
        JSONObject json = new JSONObject();
        json.put("id", message.getId());
        json.put("senderId", message.getSenderId());
        json.put("senderName", message.getSenderName());
        json.put("recipientId", message.getRecipientId());
        json.put("recipientName", message.getRecipientName());
        json.put("type", message.getType());
        json.put("content", message.getContent());
        json.put("sentAt", message.getSentAt().getTime());
        json.put("read", message.isRead());
        return json;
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