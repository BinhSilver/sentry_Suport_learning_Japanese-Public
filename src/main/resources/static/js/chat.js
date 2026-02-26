// Chat Application
let stompClient = null;
let currentUserId = null;
let currentConversationId = null;
let currentRecipientId = null;
let isConnected = false;
let reconnectAttempts = 0;
const MAX_RECONNECT_ATTEMPTS = 5;

// Initialize chat when DOM is ready
document.addEventListener('DOMContentLoaded', function() {
    currentUserId = parseInt(document.getElementById('currentUserId')?.value);
    const selectedConversationId = document.getElementById('selectedConversationId')?.value;
    const errorMessage = document.getElementById('errorMessage')?.textContent;

    if (errorMessage) {
        alert(errorMessage);
    }

    if (currentUserId) {
        connectWebSocket();
        loadConversations();

        // If there's a selected conversation, open it
        if (selectedConversationId) {
            currentConversationId = parseInt(selectedConversationId);
            setTimeout(() => {
                loadMessages(currentConversationId);
            }, 1000);
        }
    }

    setupEventListeners();
});

// Setup event listeners
function setupEventListeners() {
    // Send message on button click
    document.getElementById('sendMessageBtn')?.addEventListener('click', sendMessage);

    // Send message on Enter (Shift+Enter for new line)
    document.getElementById('messageInput')?.addEventListener('keypress', function(e) {
        if (e.key === 'Enter' && !e.shiftKey) {
            e.preventDefault();
            sendMessage();
        }
    });

    // Auto-resize textarea
    document.getElementById('messageInput')?.addEventListener('input', function() {
        this.style.height = 'auto';
        this.style.height = (this.scrollHeight) + 'px';
    });

    // Search conversations
    document.getElementById('searchConversations')?.addEventListener('input', function(e) {
        const searchTerm = e.target.value.toLowerCase();
        filterConversations(searchTerm);
    });

    // Back button for mobile
    document.getElementById('backToConversations')?.addEventListener('click', function() {
        document.getElementById('chatSidebar').classList.remove('show');
    });

    // Load more messages on scroll
    document.getElementById('chatMessages')?.addEventListener('scroll', function() {
        if (this.scrollTop === 0 && currentConversationId) {
            // Load more messages when scrolled to top
            // TODO: Implement pagination
        }
    });
}

// Connect to WebSocket
function connectWebSocket() {
    // WebSocket sẽ tự động gửi cookies (bao gồm JWT_TOKEN) trong handshake
    // Backend WebSocketAuthInterceptor sẽ đọc token từ cookie
    const socket = new SockJS('/ws');
    stompClient = Stomp.over(socket);

    // Disable debug output
    stompClient.debug = null;

    stompClient.connect({}, function(frame) {
        isConnected = true;
        reconnectAttempts = 0;

        // Subscribe to personal message queue
        stompClient.subscribe('/queue/' + currentUserId + '/messages', function(message) {
            const messageData = JSON.parse(message.body);
            handleIncomingMessage(messageData);
        });

        // Subscribe to typing indicator
        stompClient.subscribe('/queue/' + currentUserId + '/typing', function(message) {
            handleTypingIndicator(message.body);
        });

        // Subscribe to unread count updates (real-time)
        stompClient.subscribe('/queue/' + currentUserId + '/unread-count', function(message) {
            const count = JSON.parse(message.body);
            updateNavBadge(count);
        });

        // Subscribe to error messages
        stompClient.subscribe('/queue/' + currentUserId + '/errors', function(message) {
            const errorMessage = message.body;
            console.error('Chat error:', errorMessage);
            alert('Lỗi: ' + errorMessage);
        });

        // Request unread count sau khi đã subscribe xong
        stompClient.send('/app/chat.unread-count', {}, '');

    }, function(error) {
        console.error('WebSocket connection error:', error);
        isConnected = false;
        attemptReconnect();
    });
}

// Attempt to reconnect
function attemptReconnect() {
    if (reconnectAttempts < MAX_RECONNECT_ATTEMPTS) {
        reconnectAttempts++;
        setTimeout(() => {
            connectWebSocket();
        }, 3000 * reconnectAttempts);
    } else {
        alert('Connection lost. Please refresh the page.');
    }
}

// Load conversations list
async function loadConversations() {
    try {
        const response = await fetch('/api/chat/conversations', {
            credentials: 'include'  // Tự động gửi cookies (bao gồm JWT_TOKEN)
        });

        if (response.ok) {
            const conversations = await response.json();
            displayConversations(conversations);
        } else {
            console.error('Failed to load conversations');
        }
    } catch (error) {
        console.error('Error loading conversations:', error);
    }
}

// Display conversations in sidebar
function displayConversations(conversations) {
    const conversationsList = document.getElementById('conversationsList');
    
    if (conversations.length === 0) {
        conversationsList.innerHTML = '<div class="empty-state"><div class="empty-state-text">No conversations yet</div></div>';
        return;
    }

    conversationsList.innerHTML = '';

    conversations.forEach(conv => {
        const conversationItem = createConversationElement(conv);
        conversationsList.appendChild(conversationItem);
    });
}

// Create conversation element
function createConversationElement(conv) {
    const div = document.createElement('div');
    div.className = 'conversation-item';
    div.dataset.conversationId = conv.conversationID;
    div.dataset.userId = conv.otherUser.userID;

    if (currentConversationId === conv.conversationID) {
        div.classList.add('active');
    }

    const avatarText = conv.otherUser.fullName ? conv.otherUser.fullName.charAt(0).toUpperCase() : 'U';
    const lastMessageText = conv.lastMessage ? conv.lastMessage.content : 'No messages yet';
    const lastMessageTime = conv.lastMessage ? formatTime(conv.lastMessage.sentAt) : '';

    div.innerHTML = `
        <div class="conversation-avatar">
            ${conv.otherUser.avatar ? `<img src="${conv.otherUser.avatar}" alt="${conv.otherUser.fullName}">` : avatarText}
        </div>
        <div class="conversation-info">
            <div class="conversation-name">
                <span>${conv.otherUser.fullName}</span>
                <span class="conversation-time">${lastMessageTime}</span>
            </div>
            <div class="conversation-preview">${lastMessageText}</div>
        </div>
        ${conv.unreadCount > 0 ? `<div class="conversation-unread">${conv.unreadCount}</div>` : ''}
    `;

    div.addEventListener('click', function() {
        openConversation(conv.conversationID, conv.otherUser);
    });

    return div;
}

// Open conversation
function openConversation(conversationId, otherUser) {
    currentConversationId = conversationId;
    currentRecipientId = otherUser.userID;

    // Update active state in sidebar
    document.querySelectorAll('.conversation-item').forEach(item => {
        item.classList.remove('active');
    });
    document.querySelector(`[data-conversation-id="${conversationId}"]`)?.classList.add('active');

    // Update chat header
    const avatarText = otherUser.fullName ? otherUser.fullName.charAt(0).toUpperCase() : 'U';
    document.getElementById('chatHeaderName').textContent = otherUser.fullName;
    document.getElementById('chatHeaderAvatar').innerHTML = otherUser.avatar 
        ? `<img src="${otherUser.avatar}" alt="${otherUser.fullName}">`
        : `<span id="chatHeaderAvatarText">${avatarText}</span>`;
    
    document.getElementById('chatHeader').style.display = 'flex';
    document.getElementById('chatInputContainer').style.display = 'block';

    // Load messages
    loadMessages(conversationId);

    // Mark as read
    markAsRead(conversationId);

    // Show chat on mobile
    if (window.innerWidth <= 768) {
        document.getElementById('chatSidebar').classList.remove('show');
    }
}

// Load messages for conversation
async function loadMessages(conversationId, page = 0) {
    try {
        const response = await fetch(`/api/chat/messages/${conversationId}?page=${page}&size=50`, {
            credentials: 'include'  // Tự động gửi cookies
        });

        if (response.ok) {
            const messagesPage = await response.json();
            displayMessages(messagesPage.content);
        } else {
            console.error('Failed to load messages');
        }
    } catch (error) {
        console.error('Error loading messages:', error);
    }
}

// Display messages in chat area
function displayMessages(messages) {
    const chatMessages = document.getElementById('chatMessages');
    chatMessages.innerHTML = '';

    // Messages are returned in DESC order, reverse for display
    const sortedMessages = messages.reverse();

    sortedMessages.forEach(message => {
        const messageElement = createMessageElement(message);
        chatMessages.appendChild(messageElement);
    });

    // Scroll to bottom immediately (no smooth scroll on initial load)
    scrollToBottom(false);
}

// Create message element
function createMessageElement(message) {
    const div = document.createElement('div');
    const isSent = message.senderID === currentUserId;
    div.className = `message-group ${isSent ? 'sent' : 'received'}`;

    const avatarText = message.senderName ? message.senderName.charAt(0).toUpperCase() : 'U';
    
    div.innerHTML = `
        ${!isSent ? `
            <div class="message-avatar">
                ${message.senderAvatar ? `<img src="${message.senderAvatar}" alt="${message.senderName}">` : avatarText}
            </div>
        ` : ''}
        <div class="message-content">
            <div class="message-bubble">${escapeHtml(message.content)}</div>
            <div class="message-time">${formatTime(message.sentAt)}</div>
        </div>
        ${isSent ? `
            <div class="message-avatar">
                ${message.senderAvatar ? `<img src="${message.senderAvatar}" alt="${message.senderName}">` : avatarText}
            </div>
        ` : ''}
    `;

    return div;
}

// Send message
function sendMessage() {
    const messageInput = document.getElementById('messageInput');
    const content = messageInput.value.trim();

    if (!content || !currentConversationId || !isConnected) {
        return;
    }

    const messageRequest = {
        conversationID: currentConversationId,
        recipientID: currentRecipientId,
        content: content,
        type: 'TEXT'
    };

    // Send via WebSocket
    stompClient.send('/app/chat.send', {}, JSON.stringify(messageRequest));

    // Clear input
    messageInput.value = '';
    messageInput.style.height = 'auto';
}

// Handle incoming message
function handleIncomingMessage(message) {
    // If message is for current conversation, display it
    if (message.conversationID === currentConversationId) {
        const messageElement = createMessageElement(message);
        document.getElementById('chatMessages').appendChild(messageElement);
        scrollToBottom();

        // Mark as read if it's not from us
        if (message.senderID !== currentUserId) {
            markAsRead(currentConversationId);
        }
    }

    // Update conversation list
    loadConversations();
}

// Handle typing indicator
function handleTypingIndicator(text) {
    const typingIndicator = document.getElementById('typingIndicator');
    const typingText = document.getElementById('typingText');
    
    typingText.textContent = text;
    typingIndicator.style.display = 'block';

    // Hide after 3 seconds
    setTimeout(() => {
        typingIndicator.style.display = 'none';
    }, 3000);
}

// Mark conversation as read
async function markAsRead(conversationId) {
    if (!conversationId) {
        return;
    }
    
    try {
        const response = await fetch(`/api/chat/mark-read/${conversationId}`, {
            method: 'POST',
            credentials: 'include'  // Tự động gửi cookies
        });

        if (!response.ok) {
            return;
        }
        
        // Update conversation badge
        const conversationItem = document.querySelector(`[data-conversation-id="${conversationId}"]`);
        const unreadBadge = conversationItem?.querySelector('.conversation-unread');
        if (unreadBadge) {
            unreadBadge.remove();
        }
    } catch (error) {
        console.error('Error marking as read:', error);
    }
}

// Update nav badge (this will be called from nav.js too)
function updateNavBadge(count) {
    let badge = document.querySelector('.chat-notification-badge');
    
    if (count > 0) {
        if (!badge) {
            badge = document.createElement('span');
            badge.className = 'chat-notification-badge';
            // Find the chat link in nav and add badge
            const chatLink = document.querySelector('a[href="/chat"]');
            if (chatLink) {
                chatLink.style.position = 'relative';
                chatLink.appendChild(badge);
            }
        }
        badge.textContent = count > 99 ? '99+' : count;
    } else {
        if (badge) {
            badge.remove();
        }
    }
}

// Filter conversations
function filterConversations(searchTerm) {
    const conversationItems = document.querySelectorAll('.conversation-item');
    
    conversationItems.forEach(item => {
        const name = item.querySelector('.conversation-name span')?.textContent.toLowerCase();
        const preview = item.querySelector('.conversation-preview')?.textContent.toLowerCase();
        
        if (name?.includes(searchTerm) || preview?.includes(searchTerm)) {
            item.style.display = 'flex';
        } else {
            item.style.display = 'none';
        }
    });
}

// Utility functions
function scrollToBottom(smooth = true) {
    const chatMessages = document.getElementById('chatMessages');
    if (smooth) {
        chatMessages.scrollTo({
            top: chatMessages.scrollHeight,
            behavior: 'smooth'
        });
    } else {
        chatMessages.scrollTop = chatMessages.scrollHeight;
    }
}

function formatTime(dateString) {
    const date = new Date(dateString);
    const now = new Date();
    const diff = now - date;
    const seconds = Math.floor(diff / 1000);
    const minutes = Math.floor(seconds / 60);
    const hours = Math.floor(minutes / 60);
    const days = Math.floor(hours / 24);

    if (days > 0) {
        return date.toLocaleDateString();
    } else if (hours > 0) {
        return hours + 'h ago';
    } else if (minutes > 0) {
        return minutes + 'm ago';
    } else {
        return 'Just now';
    }
}

function escapeHtml(text) {
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}

// No polling - only WebSocket events for real-time updates

