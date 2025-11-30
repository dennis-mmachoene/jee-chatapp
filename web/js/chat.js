let currentUserId = null;
let currentFriendId = null;
let currentFriendName = null;
let pollingInterval = null;

// Initialize the application
document.addEventListener('DOMContentLoaded', () => {
    checkAuthentication();
    setupEventListeners();
    loadFriends();
    loadFriendRequests();
    startPolling();
});

function checkAuthentication() {
    // Check if user is logged in by attempting to fetch profile
    fetch('/ChatApp/api/users/profile')
        .then(response => {
            if (!response.ok) {
                window.location.href = 'login.html';
            }
            return response.json();
        })
        .then(data => {
            if (data.success) {
                currentUserId = data.user.id;
            }
        })
        .catch(() => {
            window.location.href = 'login.html';
        });
}

function setupEventListeners() {
    // Logout button
    document.getElementById('logoutBtn').addEventListener('click', handleLogout);
    
    // Search functionality
    document.getElementById('searchBtn').addEventListener('click', searchUsers);
    document.getElementById('searchEmail').addEventListener('keypress', (e) => {
        if (e.key === 'Enter') {
            searchUsers();
        }
    });
    
    // Message sending
    document.getElementById('sendTextBtn').addEventListener('click', sendTextMessage);
    document.getElementById('messageInput').addEventListener('keypress', (e) => {
        if (e.key === 'Enter' && !e.shiftKey) {
            e.preventDefault();
            sendTextMessage();
        }
    });
    
    // File attachment
    document.getElementById('fileInput').addEventListener('change', handleFileUpload);
    
    // Voice note
    document.getElementById('voiceNoteBtn').addEventListener('click', recordVoiceNote);
}

function handleLogout() {
    fetch('/ChatApp/api/auth/logout', { method: 'POST' })
        .then(() => {
            stopPolling();
            window.location.href = 'login.html';
        });
}

function searchUsers() {
    const email = document.getElementById('searchEmail').value.trim();
    if (!email) return;
    
    fetch(`/ChatApp/api/users/search?email=${encodeURIComponent(email)}`)
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                displaySearchResults(data.users);
            }
        })
        .catch(error => console.error('Search error:', error));
}

function displaySearchResults(users) {
    const container = document.getElementById('searchResults');
    container.innerHTML = '';
    
    users.forEach(user => {
        if (user.id === currentUserId) return; // Don't show current user
        
        const item = document.createElement('div');
        item.className = 'search-result-item';
        item.innerHTML = `
            <div>
                <strong>${escapeHtml(user.fullName)}</strong><br>
                <small>${escapeHtml(user.email)}</small>
            </div>
            <button class="btn btn-primary" onclick="sendFriendRequest('${escapeHtml(user.email)}')">
                Add Friend
            </button>
        `;
        container.appendChild(item);
    });
}

function sendFriendRequest(recipientEmail) {
    fetch('/ChatApp/api/friends/request', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ recipientEmail })
    })
    .then(response => response.json())
    .then(data => {
        if (data.success) {
            alert('Friend request sent!');
            document.getElementById('searchResults').innerHTML = '';
            document.getElementById('searchEmail').value = '';
        } else {
            alert(data.error || 'Failed to send friend request');
        }
    })
    .catch(error => console.error('Friend request error:', error));
}

function loadFriends() {
    fetch('/ChatApp/api/friends')
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                displayFriends(data.friends);
            }
        })
        .catch(error => console.error('Load friends error:', error));
}

function displayFriends(friends) {
    const container = document.getElementById('friendsList');
    container.innerHTML = '';
    
    if (friends.length === 0) {
        container.innerHTML = '<p style="color: #999; text-align: center;">No friends yet</p>';
        return;
    }
    
    friends.forEach(friend => {
        const item = document.createElement('div');
        item.className = 'friend-item';
        item.innerHTML = `
            <strong>${escapeHtml(friend.fullName)}</strong><br>
            <small>${escapeHtml(friend.email)}</small>
        `;
        item.onclick = () => selectFriend(friend.id, friend.fullName);
        container.appendChild(item);
    });
}

function selectFriend(friendId, friendName) {
    currentFriendId = friendId;
    currentFriendName = friendName;
    
    // Update UI
    document.getElementById('noChatSelected').style.display = 'none';
    document.getElementById('chatArea').style.display = 'flex';
    document.getElementById('chatUsername').textContent = friendName;
    
    // Highlight selected friend
    document.querySelectorAll('.friend-item').forEach(item => {
        item.classList.remove('active');
    });
    event.currentTarget.classList.add('active');
    
    // Load message history
    loadMessages();
}

function loadMessages() {
    if (!currentFriendId) return;
    
    fetch(`/ChatApp/api/messages?friendId=${currentFriendId}`)
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                displayMessages(data.messages);
            }
        })
        .catch(error => console.error('Load messages error:', error));
}

function displayMessages(messages) {
    const container = document.getElementById('messagesContainer');
    container.innerHTML = '';
    
    // Reverse to show oldest first
    messages.reverse().forEach(message => {
        const messageDiv = document.createElement('div');
        messageDiv.className = message.senderId === currentUserId ? 'message sent' : 'message received';
        
        const bubble = document.createElement('div');
        bubble.className = 'message-bubble';
        
        if (message.type === 'TEXT') {
            bubble.textContent = message.content;
        } else if (message.type === 'VOICE_NOTE') {
            bubble.innerHTML = `🎤 ${escapeHtml(message.content)}`;
        } else if (message.type === 'MEDIA') {
            bubble.innerHTML = `📎 ${escapeHtml(message.content)}`;
        }
        
        const time = document.createElement('div');
        time.className = 'message-time';
        time.textContent = formatTime(message.sentAt);
        
        messageDiv.appendChild(bubble);
        messageDiv.appendChild(time);
        container.appendChild(messageDiv);
    });
    
    // Scroll to bottom
    container.scrollTop = container.scrollHeight;
}

function sendTextMessage() {
    const input = document.getElementById('messageInput');
    const content = input.value.trim();
    
    if (!content || !currentFriendId) return;
    
    fetch('/ChatApp/api/messages/send', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
            recipientId: currentFriendId,
            content: content
        })
    })
    .then(response => response.json())
    .then(data => {
        if (data.success) {
            input.value = '';
            loadMessages();
        } else {
            alert(data.error || 'Failed to send message');
        }
    })
    .catch(error => console.error('Send message error:', error));
}

function handleFileUpload(event) {
    const file = event.target.files[0];
    if (!file || !currentFriendId) return;
    
    if (file.size > 10 * 1024 * 1024) {
        alert('File size must be less than 10MB');
        return;
    }
    
    const reader = new FileReader();
    reader.onload = function(e) {
        const base64Data = e.target.result.split(',')[1];
        
        fetch('/ChatApp/api/messages/media', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                recipientId: currentFriendId,
                mediaData: base64Data,
                fileName: file.name,
                mimeType: file.type,
                fileSize: file.size
            })
        })
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                loadMessages();
                event.target.value = ''; // Reset file input
            } else {
                alert(data.error || 'Failed to upload file');
            }
        })
        .catch(error => console.error('Upload error:', error));
    };
    reader.readAsDataURL(file);
}

let mediaRecorder = null;
let audioChunks = [];

function recordVoiceNote() {
    if (!currentFriendId) {
        alert('Please select a friend first');
        return;
    }
    
    const btn = document.getElementById('voiceNoteBtn');
    
    if (mediaRecorder && mediaRecorder.state === 'recording') {
        // Stop recording
        mediaRecorder.stop();
        btn.textContent = '🎤 Voice';
        btn.style.background = '';
    } else {
        // Start recording
        navigator.mediaDevices.getUserMedia({ audio: true })
            .then(stream => {
                mediaRecorder = new MediaRecorder(stream);
                audioChunks = [];
                
                mediaRecorder.ondataavailable = (event) => {
                    audioChunks.push(event.data);
                };
                
                mediaRecorder.onstop = () => {
                    const audioBlob = new Blob(audioChunks, { type: 'audio/webm' });
                    const reader = new FileReader();
                    
                    reader.onload = function(e) {
                        const base64Audio = e.target.result.split(',')[1];
                        
                        fetch('/ChatApp/api/messages/voice', {
                            method: 'POST',
                            headers: { 'Content-Type': 'application/json' },
                            body: JSON.stringify({
                                recipientId: currentFriendId,
                                audioData: base64Audio,
                                fileName: 'voice_note_' + Date.now() + '.webm',
                                mimeType: 'audio/webm',
                                fileSize: audioBlob.size
                            })
                        })
                        .then(response => response.json())
                        .then(data => {
                            if (data.success) {
                                loadMessages();
                            } else {
                                alert(data.error || 'Failed to send voice note');
                            }
                        })
                        .catch(error => console.error('Voice note error:', error));
                    };
                    reader.readAsDataURL(audioBlob);
                    
                    // Stop all tracks
                    stream.getTracks().forEach(track => track.stop());
                };
                
                mediaRecorder.start();
                btn.textContent = '⏹️ Stop';
                btn.style.background = '#f44336';
            })
            .catch(error => {
                console.error('Microphone access error:', error);
                alert('Microphone access denied');
            });
    }
}

function loadFriendRequests() {
    fetch('/ChatApp/api/friends/requests')
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                displayFriendRequests(data.requests);
                document.getElementById('requestCount').textContent = data.requests.length;
            }
        })
        .catch(error => console.error('Load requests error:', error));
}

function displayFriendRequests(requests) {
    const container = document.getElementById('requestsList');
    container.innerHTML = '';
    
    if (requests.length === 0) {
        container.innerHTML = '<p style="color: #999; text-align: center;">No pending requests</p>';
        return;
    }
    
    requests.forEach(request => {
        const item = document.createElement('div');
        item.className = 'request-item';
        item.innerHTML = `
            <div>
                <strong>${escapeHtml(request.senderName)}</strong><br>
                <small>${escapeHtml(request.senderEmail)}</small>
            </div>
            <div class="request-actions">
                <button class="btn-accept" onclick="acceptRequest(${request.id})">Accept</button>
                <button class="btn-reject" onclick="rejectRequest(${request.id})">Reject</button>
            </div>
        `;
        container.appendChild(item);
    });
}

function acceptRequest(requestId) {
    fetch(`/ChatApp/api/friends/accept/${requestId}`, {
        method: 'POST'
    })
    .then(response => response.json())
    .then(data => {
        if (data.success) {
            loadFriendRequests();
            loadFriends();
        } else {
            alert(data.error || 'Failed to accept request');
        }
    })
    .catch(error => console.error('Accept request error:', error));
}

function rejectRequest(requestId) {
    fetch(`/ChatApp/api/friends/reject/${requestId}`, {
        method: 'POST'
    })
    .then(response => response.json())
    .then(data => {
        if (data.success) {
            loadFriendRequests();
        } else {
            alert(data.error || 'Failed to reject request');
        }
    })
    .catch(error => console.error('Reject request error:', error));
}

function startPolling() {
    // Poll for new messages and notifications every 3 seconds
    pollingInterval = setInterval(() => {
        if (currentFriendId) {
            loadMessages();
        }
        loadFriendRequests();
    }, 3000);
}

function stopPolling() {
    if (pollingInterval) {
        clearInterval(pollingInterval);
    }
}

function formatTime(timestamp) {
    const date = new Date(timestamp);
    const now = new Date();
    const diff = now - date;
    
    if (diff < 60000) {
        return 'Just now';
    } else if (diff < 3600000) {
        return Math.floor(diff / 60000) + 'm ago';
    } else if (diff < 86400000) {
        return Math.floor(diff / 3600000) + 'h ago';
    } else {
        return date.toLocaleDateString() + ' ' + date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    }
}

function escapeHtml(text) {
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}

// Make functions globally accessible
window.sendFriendRequest = sendFriendRequest;
window.acceptRequest = acceptRequest;
window.rejectRequest = rejectRequest;