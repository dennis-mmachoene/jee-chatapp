package com.enterprise.chat.ejb;

import com.enterprise.chat.entity.FriendRequest;
import com.enterprise.chat.entity.Friendship;
import com.enterprise.chat.entity.User;

import javax.annotation.Resource;
import javax.ejb.EJB;
import javax.ejb.Stateless;
import javax.jms.*;
import javax.persistence.EntityManager;
import javax.persistence.NoResultException;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

@Stateless
public class FriendServiceBean {
    
    private static final Logger logger = Logger.getLogger(FriendServiceBean.class.getName());
    
    @PersistenceContext(unitName = "ChatAppPU")
    private EntityManager em;
    
    @EJB
    private UserServiceBean userService;
    
    @Resource(lookup = "jms/NotificationQueueFactory")
    private ConnectionFactory connectionFactory;
    
    @Resource(lookup = "jms/NotificationQueue")
    private Queue notificationQueue;
    
    public FriendRequest sendFriendRequest(Long senderId, String recipientEmail) {
        User sender = userService.findUserById(senderId);
        User recipient = userService.findUserByEmail(recipientEmail);
        
        if (sender == null || recipient == null) {
            throw new IllegalArgumentException("Invalid sender or recipient");
        }
        
        if (sender.getId().equals(recipient.getId())) {
            throw new IllegalArgumentException("Cannot send friend request to yourself");
        }
        
        // Check if friendship already exists
        if (areFriends(senderId, recipient.getId())) {
            throw new IllegalArgumentException("Already friends with this user");
        }
        
        // Check if pending request exists
        FriendRequest existingRequest = findPendingRequest(senderId, recipient.getId());
        if (existingRequest != null) {
            throw new IllegalArgumentException("Friend request already pending");
        }
        
        FriendRequest request = new FriendRequest(sender, recipient);
        em.persist(request);
        
        // Send notification
        sendNotification("FRIEND_REQUEST", recipient.getId(), request.getId(), 
                        sender.getFullName() + " sent you a friend request");
        
        logger.info("Friend request sent from " + sender.getEmail() + " to " + recipient.getEmail());
        return request;
    }
    
    public FriendRequest acceptFriendRequest(Long requestId, Long userId) {
        FriendRequest request = findRequestById(requestId);
        
        if (request == null) {
            throw new IllegalArgumentException("Friend request not found");
        }
        
        if (!request.getRecipient().getId().equals(userId)) {
            throw new IllegalArgumentException("Not authorized to accept this request");
        }
        
        if (request.getStatus() != FriendRequest.RequestStatus.PENDING) {
            throw new IllegalArgumentException("Friend request is not pending");
        }
        
        request.setStatus(FriendRequest.RequestStatus.ACCEPTED);
        request.setRespondedAt(new Date());
        em.merge(request);
        
        // Create friendship
        Friendship friendship = new Friendship(request.getSender(), request.getRecipient());
        em.persist(friendship);
        
        // Send notification to sender
        sendNotification("FRIEND_REQUEST_ACCEPTED", request.getSender().getId(), friendship.getId(),
                        request.getRecipient().getFullName() + " accepted your friend request");
        
        logger.info("Friend request accepted: " + requestId);
        return request;
    }
    
    public FriendRequest rejectFriendRequest(Long requestId, Long userId) {
        FriendRequest request = findRequestById(requestId);
        
        if (request == null) {
            throw new IllegalArgumentException("Friend request not found");
        }
        
        if (!request.getRecipient().getId().equals(userId)) {
            throw new IllegalArgumentException("Not authorized to reject this request");
        }
        
        if (request.getStatus() != FriendRequest.RequestStatus.PENDING) {
            throw new IllegalArgumentException("Friend request is not pending");
        }
        
        request.setStatus(FriendRequest.RequestStatus.REJECTED);
        request.setRespondedAt(new Date());
        em.merge(request);
        
        // Send notification to sender
        sendNotification("FRIEND_REQUEST_REJECTED", request.getSender().getId(), requestId,
                        request.getRecipient().getFullName() + " declined your friend request");
        
        logger.info("Friend request rejected: " + requestId);
        return request;
    }
    
    public List<FriendRequest> getPendingRequests(Long userId) {
        TypedQuery<FriendRequest> query = em.createNamedQuery(
            "FriendRequest.findPendingByRecipient", FriendRequest.class);
        query.setParameter("recipientId", userId);
        return query.getResultList();
    }
    
    public List<User> getFriends(Long userId) {
        TypedQuery<Friendship> query = em.createNamedQuery("Friendship.findByUser", Friendship.class);
        query.setParameter("userId", userId);
        List<Friendship> friendships = query.getResultList();
        
        User user = userService.findUserById(userId);
        List<User> friends = new ArrayList<>();
        for (Friendship friendship : friendships) {
            friends.add(friendship.getFriend(user));
        }
        
        return friends;
    }
    
    public boolean areFriends(Long userId1, Long userId2) {
        TypedQuery<Long> query = em.createNamedQuery("Friendship.existsBetweenUsers", Long.class);
        query.setParameter("userId1", userId1);
        query.setParameter("userId2", userId2);
        return query.getSingleResult() > 0;
    }
    
    private FriendRequest findRequestById(Long requestId) {
        try {
            TypedQuery<FriendRequest> query = em.createNamedQuery(
                "FriendRequest.findById", FriendRequest.class);
            query.setParameter("id", requestId);
            return query.getSingleResult();
        } catch (NoResultException e) {
            return null;
        }
    }
    
    private FriendRequest findPendingRequest(Long senderId, Long recipientId) {
        try {
            TypedQuery<FriendRequest> query = em.createNamedQuery(
                "FriendRequest.findBySenderAndRecipient", FriendRequest.class);
            query.setParameter("senderId", senderId);
            query.setParameter("recipientId", recipientId);
            List<FriendRequest> requests = query.getResultList();
            
            for (FriendRequest request : requests) {
                if (request.getStatus() == FriendRequest.RequestStatus.PENDING) {
                    return request;
                }
            }
            return null;
        } catch (NoResultException e) {
            return null;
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
            logger.info("Notification sent: " + type + " to user " + userId);
            
        } catch (JMSException e) {
            logger.log(Level.SEVERE, "Failed to send notification", e);
        }
    }
}