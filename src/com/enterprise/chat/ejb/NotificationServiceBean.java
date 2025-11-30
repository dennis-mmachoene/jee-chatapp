package com.enterprise.chat.ejb;

import com.enterprise.chat.dto.NotificationDTO;

import javax.ejb.Singleton;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

@Singleton
public class NotificationServiceBean {
    
    private static final Logger logger = Logger.getLogger(NotificationServiceBean.class.getName());
    
    private final Map<Long, List<NotificationDTO>> userNotifications = new ConcurrentHashMap<>();
    
    public void addNotification(Long userId, NotificationDTO notification) {
        userNotifications.computeIfAbsent(userId, k -> new ArrayList<>()).add(notification);
        logger.info("Notification added for user " + userId + ": " + notification.getType());
    }
    
    public List<NotificationDTO> getNotifications(Long userId) {
        return new ArrayList<>(userNotifications.getOrDefault(userId, new ArrayList<>()));
    }
    
    public void clearNotifications(Long userId) {
        userNotifications.remove(userId);
        logger.info("Notifications cleared for user " + userId);
    }
    
    public int getUnreadCount(Long userId) {
        return userNotifications.getOrDefault(userId, new ArrayList<>()).size();
    }
}