package com.enterprise.chat.dto;

import java.io.Serializable;

public class NotificationDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private String type;
    private Long userId;
    private Long relatedId;
    private String message;
    private Object data;

    public NotificationDTO() {}

    public NotificationDTO(String type, Long userId, Long relatedId, String message) {
        this.type = type;
        this.userId = userId;
        this.relatedId = relatedId;
        this.message = message;
    }

    // Getters and Setters
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Long getRelatedId() { return relatedId; }
    public void setRelatedId(Long relatedId) { this.relatedId = relatedId; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public Object getData() { return data; }
    public void setData(Object data) { this.data = data; }
}