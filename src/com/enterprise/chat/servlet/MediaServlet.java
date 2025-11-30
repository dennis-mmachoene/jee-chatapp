package com.enterprise.chat.servlet;

import com.enterprise.chat.ejb.MessageServiceBean;
import com.enterprise.chat.entity.Message;
import com.enterprise.chat.entity.MediaAttachment;

import javax.ejb.EJB;
import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import org.json.JSONObject;

@WebServlet(urlPatterns = {"/api/messages/media", "/api/media/*"})
@MultipartConfig
public class MediaServlet extends HttpServlet {
    
    @EJB
    private MessageServiceBean messageService;
    
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Not authenticated");
            return;
        }
        
        try {
            handleGetMedia(request, response);
        } catch (Exception e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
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
        
        try {
            handleUploadMedia(request, response, userId);
        } catch (Exception e) {
            sendErrorResponse(response, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        }
    }
    
    private void handleUploadMedia(HttpServletRequest request, HttpServletResponse response,
                                  Long userId) throws IOException {
        
        JSONObject json = readRequestBody(request);
        
        Long recipientId = json.optLong("recipientId");
        String base64Media = json.optString("mediaData");
        String fileName = json.optString("fileName");
        String mimeType = json.optString("mimeType");
        long fileSize = json.optLong("fileSize");
        
        Message message = messageService.sendMediaMessage(userId, recipientId, base64Media,
                                                         fileName, mimeType, fileSize);
        
        JSONObject responseJson = new JSONObject();
        responseJson.put("success", true);
        responseJson.put("message", "Media uploaded successfully");
        responseJson.put("messageId", message.getId());
        
        sendJsonResponse(response, HttpServletResponse.SC_OK, responseJson);
    }
    
    private void handleGetMedia(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        
        String pathInfo = request.getPathInfo();
        if (pathInfo == null || pathInfo.length() <= 1) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid media ID");
            return;
        }
        
        Long messageId = Long.parseLong(pathInfo.substring(1));
        MediaAttachment attachment = messageService.getMediaAttachment(messageId);
        
        if (attachment == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Media not found");
            return;
        }
        
        response.setContentType(attachment.getMimeType());
        response.setHeader("Content-Disposition", "inline; filename=\"" + attachment.getFileName() + "\"");
        
        // Decode Base64 and write to response
        byte[] mediaBytes = java.util.Base64.getDecoder().decode(attachment.getBase64Data());
        response.getOutputStream().write(mediaBytes);
        response.getOutputStream().flush();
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