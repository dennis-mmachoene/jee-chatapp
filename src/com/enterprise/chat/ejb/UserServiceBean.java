package com.enterprise.chat.ejb;

import com.enterprise.chat.entity.User;
import com.enterprise.chat.util.PasswordUtil;
import com.enterprise.chat.util.ValidationUtil;

import javax.ejb.Stateless;
import javax.persistence.EntityManager;
import javax.persistence.NoResultException;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;
import java.util.Date;
import java.util.List;
import java.util.logging.Logger;

@Stateless
public class UserServiceBean {
    
    private static final Logger logger = Logger.getLogger(UserServiceBean.class.getName());
    
    @PersistenceContext(unitName = "ChatAppPU")
    private EntityManager em;
    
    public User registerUser(String email, String password, String fullName) {
        if (!ValidationUtil.isValidEmail(email)) {
            throw new IllegalArgumentException("Invalid email format");
        }
        
        if (!ValidationUtil.isValidPassword(password)) {
            throw new IllegalArgumentException("Password must be at least 8 characters");
        }
        
        if (!ValidationUtil.isNotEmpty(fullName)) {
            throw new IllegalArgumentException("Full name is required");
        }
        
        // Check if email already exists
        if (findUserByEmail(email) != null) {
            throw new IllegalArgumentException("Email already registered");
        }
        
        String passwordHash = PasswordUtil.hashPassword(password);
        User user = new User(email, passwordHash, fullName);
        em.persist(user);
        
        logger.info("User registered: " + email);
        return user;
    }
    
    public User authenticateUser(String email, String password) {
        User user = findUserByEmail(email);
        
        if (user == null) {
            throw new IllegalArgumentException("Invalid email or password");
        }
        
        if (!user.isActive()) {
            throw new IllegalArgumentException("Account is inactive");
        }
        
        if (!PasswordUtil.verifyPassword(password, user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid email or password");
        }
        
        user.setLastLogin(new Date());
        em.merge(user);
        
        logger.info("User authenticated: " + email);
        return user;
    }
    
    public User findUserByEmail(String email) {
        try {
            TypedQuery<User> query = em.createNamedQuery("User.findByEmail", User.class);
            query.setParameter("email", email);
            return query.getSingleResult();
        } catch (NoResultException e) {
            return null;
        }
    }
    
    public User findUserById(Long userId) {
        return em.find(User.class, userId);
    }
    
    public List<User> searchUsersByEmail(String emailPattern) {
        TypedQuery<User> query = em.createNamedQuery("User.findByEmailPattern", User.class);
        query.setParameter("pattern", "%" + emailPattern + "%");
        query.setMaxResults(20);
        return query.getResultList();
    }
    
    public List<User> getAllUsers() {
        TypedQuery<User> query = em.createNamedQuery("User.findAll", User.class);
        return query.getResultList();
    }
    
    public void updateUser(User user) {
        em.merge(user);
    }
    
    public void deactivateUser(Long userId) {
        User user = findUserById(userId);
        if (user != null) {
            user.setActive(false);
            em.merge(user);
            logger.info("User deactivated: " + user.getEmail());
        }
    }
}