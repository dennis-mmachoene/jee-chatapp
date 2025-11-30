package com.enterprise.chat.ejb;

import com.enterprise.chat.entity.MediaAttachment;
import com.enterprise.chat.entity.Message;
import com.enterprise.chat.entity.User;
import com.enterprise.chat.util.Base64Util;

import javax.annotation.Resource;
import javax.ejb.EJB;
import javax.ejb.Stateless;
import javax.jms.*;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

@Stateless
public class MessageServiceBean {
    
    private static final Logger logger = Logger.getLogger(MessageServiceBean.class.getName());
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10MB
    
    @PersistenceContext(unitName = "ChatAppPU")
    private EntityManager em;
    
    @EJB
    private UserServiceBean userService;
    
    @EJB
    private FriendServiceBean friendService;
    
    @Resource(lookup = "jms/NotificationQueueFactory")
    private ConnectionFactory connectionFactory;
    
    @Resource(lookup = "jms/NotificationQueue")
    private Queue notificationQueue;
    
    public Message sendTextMessage(Long senderId, Long recipientId, String content) {
        validateMessageRecipients(senderId, recipientId);
        
        User sender = userService.findUserById(senderId);
        User recipient = userService.findUserById(recipientId);
        
        Message message = new Message(sender, recipient, Message.MessageType.TEXT, content);
        em.persist(message);
        
        sendNotification("NEW_MESSAGE", recipientId, message.getId(),
                        "New message from " + sender.getFullName());
        
        logger.info("Text message sent from " + senderId + " to " + recipientId);
        return message;
    }
    
    public Message sendVoiceNote(Long senderId, Long recipientId, String base64Audio, 
                                String fileName, String mimeType, long fileSize) {
        validateMessageRecipients(senderId, recipientId);
        validateMediaFile(fileSize, base64Audio);
        
        User sender = userService.findUserById(senderId);
        User recipient = userService.findUserById(recipientId);
        
        Message message = new Message(sender, recipient, Message.MessageType.VOICE_NOTE, 
                                     "Voice note: " + fileName);
        em.persist(message);
        
        MediaAttachment attachment = new MediaAttachment(message, fileName, mimeType, 
                                                        fileSize, base64Audio);
        em.persist(attachment);
        
        sendNotification("NEW_VOICE_NOTE", recipientId, message.getId(),
                        sender.getFullName() + " sent you a voice note");
        
        logger.info("Voice note sent from " + senderId + " to " + recipientId);
        return message;
    }
    
    public Message sendMediaMessage(Long senderId, Long recipientId, String base64Media,
                                   String fileName, String mimeType, long fileSize) {
        validateMessageRecipients(senderId, recipientId);
        validateMediaFile(fileSize, base64Media);
        
        User sender = userService.findUserById(senderId);
        User recipient = userService.findUserById(recipientId);
        
        Message message = new Message(sender, recipient, Message.MessageType.MEDIA,
                                     "Media file: " + fileName);
        em.persist(message);
        
        MediaAttachment attachment = new MediaAttachment(message, fileName, mimeType,
                                                        fileSize, base64Media);
        em.persist(attachment);
        
        sendNotification("NEW_MEDIA", recipientId, message.getId(),
                        sender.getFullName() + " sent you a file");
        
        logger.info("Media message sent from " + senderId + " to " + recipientId);
        return message;
    }
    
    public List<Message> getMessageHistory(Long user1Id, Long user2Id, int maxResults) {
        TypedQuery<Message> query = em.createNamedQuery("Message.findBetweenUsers", Message.class);
        query.setParameter("user1Id", user1Id);
        query.setParameter("user2Id", user2Id);
        query.setMaxResults(maxResults);
        return query.getResultList();
    }
    
    public Message markAsRead(Long messageId, Long userId) {
        Message message = em.find(Message.class, messageId);
        
        if (message == null) {
            throw new IllegalArgumentException("Message not found");
        }
        
        if (!message.getRecipient().getId().equals(userId)) {
            throw new IllegalArgumentException("Not authorized to mark this message as read");
        }
        
        message.setRead(true);
        em.merge(message);
        
        return message;
    }
    
    public MediaAttachment getMediaAttachment(Long messageId) {
        Message message = em.find(Message.class, messageId);
        if (message == null || message.getAttachments() == null || message.getAttachments().isEmpty()) {
            return null;
        }
        return message.getAttachments().get(0);
    }
    
    private void validateMessageRecipients(Long senderId, Long recipientId) {
        if (senderId.equals(recipientId)) {
            throw new IllegalArgumentException("Cannot send message to yourself");
        }
        
        if (!friendService.areFriends(senderId, recipientId)) {
            throw new IllegalArgumentException("Can only send messages to friends");
        }
    }
    
    private void validateMediaFile(long fileSize, String base64Data) {
        if (fileSize > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("File size exceeds maximum limit of 10MB");
        }
        
        if (!Base64Util.isValidBase64(base64Data)) {
            throw new IllegalArgumentException("Invalid Base64 data");
        }
    }
    
    private void sendNotification(String type, Long userId, Long relatedId, String message) {
        try (Connection connection = connectionFactory.createConnection();
             Session session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE)) {
            
            MessageProducer producer = session.createProducer(notificationQueue);
            
            ObjectMessage objectMessage = session.createObjectMessage();
            objectMessage.setStringProperty("type", type);
            objectMessage.setLongProperty("userId", userId);
            objectMessage.setLongProperty("relatedId", relatedId);
            objectMessage.setStringProperty("message", message);
            
            producer.send(objectMessage);
            
        } catch (JMSException e) {
            logger.log(Level.SEVERE, "Failed to send notification", e);
        }
    }
}