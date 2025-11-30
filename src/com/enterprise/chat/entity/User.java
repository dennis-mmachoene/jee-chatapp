package com.enterprise.chat.entity;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.Date;
import java.util.Objects;

@Entity
@Table(name = "users", uniqueConstraints = {
    @UniqueConstraint(columnNames = "email")
})
@NamedQueries({
    @NamedQuery(name = "User.findByEmail", 
                query = "SELECT u FROM User u WHERE u.email = :email"),
    @NamedQuery(name = "User.findByEmailPattern", 
                query = "SELECT u FROM User u WHERE u.email LIKE :pattern"),
    @NamedQuery(name = "User.findAll", 
                query = "SELECT u FROM User u")
})
public class User implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 255)
    private String email;

    @Column(nullable = false, length = 255)
    private String passwordHash;

    @Column(nullable = false, length = 100)
    private String fullName;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(nullable = false)
    private Date createdAt;

    @Temporal(TemporalType.TIMESTAMP)
    private Date lastLogin;

    @Column(nullable = false)
    private boolean active = true;

    @PrePersist
    protected void onCreate() {
        createdAt = new Date();
    }

    // Constructors
    public User() {}

    public User(String email, String passwordHash, String fullName) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public Date getCreatedAt() { return createdAt; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }

    public Date getLastLogin() { return lastLogin; }
    public void setLastLogin(Date lastLogin) { this.lastLogin = lastLogin; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User)) return false;
        User user = (User) o;
        return Objects.equals(id, user.id) && Objects.equals(email, user.email);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, email);
    }
}

// ============================================================================
// FILE: src/com/enterprise/chat/entity/FriendRequest.java
// ============================================================================


// ============================================================================
// FILE: src/com/enterprise/chat/entity/Friendship.java
// ============================================================================


// ============================================================================
// FILE: src/com/enterprise/chat/entity/Message.java
// ============================================================================


// ============================================================================
// FILE: src/com/enterprise/chat/entity/MediaAttachment.java
// ============================================================================


// ============================================================================
// FILE: src/com/enterprise/chat/dto/UserDTO.java
// ============================================================================


// ============================================================================
// FILE: src/com/enterprise/chat/dto/MessageDTO.java
// ============================================================================


// ============================================================================
// FILE: src/com/enterprise/chat/dto/NotificationDTO.java
// ============================================================================


// ============================================================================
// FILE: src/com/enterprise/chat/util/PasswordUtil.java
// ============================================================================


// ============================================================================
// FILE: src/com/enterprise/chat/util/Base64Util.java
// ============================================================================


// ============================================================================
// FILE: src/com/enterprise/chat/util/ValidationUtil.java
// ============================================================================
