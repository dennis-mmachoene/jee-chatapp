package com.enterprise.chat.mdb;

import com.enterprise.chat.dto.NotificationDTO;
import com.enterprise.chat.ejb.NotificationServiceBean;

import javax.ejb.ActivationConfigProperty;
import javax.ejb.EJB;
import javax.ejb.MessageDriven;
import javax.jms.JMSException;
import javax.jms.Message;
import javax.jms.MessageListener;
import javax.jms.ObjectMessage;
import java.util.logging.Level;
import java.util.logging.Logger;

@MessageDriven(
    activationConfig = {
        @ActivationConfigProperty(propertyName = "destinationType", propertyValue = "javax.jms.Queue"),
        @ActivationConfigProperty(propertyName = "destinationLookup", propertyValue = "jms/NotificationQueue")
    }
)
public class NotificationMDB implements MessageListener {
    
    private static final Logger logger = Logger.getLogger(NotificationMDB.class.getName());
    
    @EJB
    private NotificationServiceBean notificationService;
    
    @Override
    public void onMessage(Message message) {
        try {
            if (message instanceof ObjectMessage) {
                String type = message.getStringProperty("type");
                Long userId = message.getLongProperty("userId");
                Long relatedId = message.getLongProperty("relatedId");
                String notificationMessage = message.getStringProperty("message");
                
                NotificationDTO notification = new NotificationDTO(type, userId, relatedId, notificationMessage);
                notificationService.addNotification(userId, notification);
                
                logger.info("Notification processed: " + type + " for user " + userId);
            }
        } catch (JMSException e) {
            logger.log(Level.SEVERE, "Error processing notification", e);
        }
    }
}