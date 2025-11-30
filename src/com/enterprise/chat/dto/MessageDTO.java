package com.enterprise.chat.dto;

import com.enterprise.chat.entity.Message;
import java.io.Serializable;
import java.util.Date;

public class MessageDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long senderId;
    private String senderName;
    private Long recipientId;
    private String recipientName;
    private String type;
    private String content;
    private Date sentAt;
    private boolean read;

    public MessageDTO() {}

    public MessageDTO(Message message) {
        this.id = message.getId();
        this.senderId = message.getSender().getId();
        this.senderName = message.getSender().getFullName();
        this.recipientId = message.getRecipient().getId();
        this.recipientName = message.getRecipient().getFullName();
        this.type = message.getType().name();
        this.content = message.getContent();
        this.sentAt = message.getSentAt();
        this.read = message.isRead();
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getSenderId() { return senderId; }
    public void setSenderId(Long senderId) { this.senderId = senderId; }

    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }

    public Long getRecipientId() { return recipientId; }
    public void setRecipientId(Long recipientId) { this.recipientId = recipientId; }

    public String getRecipientName() { return recipientName; }
    public void setRecipientName(String recipientName) { this.recipientName = recipientName; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public Date getSentAt() { return sentAt; }
    public void setSentAt(Date sentAt) { this.sentAt = sentAt; }

    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
}