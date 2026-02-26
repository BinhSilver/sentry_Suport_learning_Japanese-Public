// Toggle profile dropdown if present
(function(){
  const btn = document.getElementById('profileBtn');
  const menu = document.getElementById('profileMenu');
  if (!btn || !menu) return;
  btn.addEventListener('click', function(e){
    e.stopPropagation();
    menu.classList.toggle('show');
  });
  document.addEventListener('click', function(){
    if (menu.classList.contains('show')) menu.classList.remove('show');
  });
})();

// Language selector functionality
(function(){
  const langSelectors = document.querySelectorAll('select');
  langSelectors.forEach(function(selector) {
    if (selector.querySelector('option[value="EN"]') && selector.querySelector('option[value="VI"]')) {
      // This is a language selector
      selector.addEventListener('change', function() {
        const selectedLang = this.value.toLowerCase(); // en or vi
        // Redirect with lang parameter
        const currentUrl = window.location.href;
        const url = new URL(currentUrl);
        url.searchParams.set('lang', selectedLang);
        window.location.href = url.toString();
      });
    }
  });
})();

// Update nav badge
function updateNavBadge(count) {
    // Tìm link Messages - có thể là href="/chat" hoặc href chứa "/chat"
    let chatLink = document.querySelector('a[href="/chat"]');
    if (!chatLink) {
        // Fallback: tìm link có text "Messages"
        const links = document.querySelectorAll('a');
        for (let link of links) {
            if (link.textContent.trim() === 'Messages' || link.getAttribute('href')?.includes('/chat')) {
                chatLink = link;
                break;
            }
        }
    }

    // Cập nhật badge cho link Messages
    if (chatLink) {
        let badge = chatLink.querySelector('.chat-notification-badge');

        if (count > 0) {
            if (!badge) {
                badge = document.createElement('span');
                badge.className = 'chat-notification-badge';
                chatLink.style.position = 'relative';
                chatLink.appendChild(badge);
            }
            badge.textContent = count > 99 ? '99+' : count;
        } else {
            if (badge) {
                badge.remove();
            }
        }
    }

    // Tìm nút Social dropdown và cập nhật badge cho nó
    // Tìm button dropdown gần nhất với link chat
    const socialButton = chatLink ? chatLink.closest('.dropdown')?.querySelector('button.dropdown-btn') : null;
    if (socialButton) {
        let socialBadge = socialButton.querySelector('.social-notification-badge');

        if (count > 0) {
            if (!socialBadge) {
                socialBadge = document.createElement('span');
                socialBadge.className = 'social-notification-badge';
                socialButton.style.position = 'relative';
                socialButton.appendChild(socialBadge);
            }
            socialBadge.textContent = count > 99 ? '99+' : count;
        } else {
            if (socialBadge) {
                socialBadge.remove();
            }
        }
    }
}

// WebSocket connection for real-time unread count updates
if (typeof navStompClient === 'undefined') {
    var navStompClient = null;
}

// Dropdown functionality
(function(){
    function initDropdowns() {
        // Handle dropdown buttons - use a flag to prevent duplicate binding
        const dropdownBtns = document.querySelectorAll('.dropdown-btn:not([data-dropdown-initialized])');
        dropdownBtns.forEach(btn => {
            btn.setAttribute('data-dropdown-initialized', 'true');
            
            btn.addEventListener('click', function(e) {
                e.preventDefault();
                e.stopPropagation();

                // Find dropdown content - support both structures:
                // 1. Content as next sibling: <button>...</button><div class="dropdown-content">
                // 2. Content inside dropdown: <li class="dropdown"><button>...</button><div class="dropdown-content">
                const dropdown = this.closest('.dropdown');
                let content = this.nextElementSibling;
                
                // If nextElementSibling is not dropdown-content, search in parent dropdown
                if (!content || !content.classList.contains('dropdown-content')) {
                    content = dropdown ? dropdown.querySelector('.dropdown-content') : null;
                }

                if (!content) return;

                // Close other dropdowns
                document.querySelectorAll('.dropdown-content.show').forEach(otherContent => {
                    if (otherContent !== content) {
                        otherContent.classList.remove('show');
                        if (otherContent.parentElement) {
                            otherContent.parentElement.classList.remove('active');
                        }
                    }
                });

                // Toggle current dropdown
                content.classList.toggle('show');
                if (dropdown) {
                    dropdown.classList.toggle('active');
                }
            });
        });

        // Prevent dropdown from closing when clicking inside (only bind once)
        document.querySelectorAll('.dropdown-content:not([data-click-handler-bound])').forEach(content => {
            content.setAttribute('data-click-handler-bound', 'true');
            content.addEventListener('click', function(e) {
                e.stopPropagation();
            });
        });
    }

    // Initialize when DOM is ready
    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', initDropdowns);
    } else {
        // DOM already loaded, initialize immediately
        initDropdowns();
    }

    // Close dropdowns when clicking outside (only bind once)
    if (!window.navDropdownClickHandlerBound) {
        window.navDropdownClickHandlerBound = true;
        document.addEventListener('click', function(e) {
            // Don't close if clicking inside a dropdown
            if (e.target.closest('.dropdown')) return;
            
            document.querySelectorAll('.dropdown-content.show').forEach(content => {
                content.classList.remove('show');
                if (content.parentElement) {
                    content.parentElement.classList.remove('active');
                }
            });
        });
    }
})();

// Load unread count when page loads (if user is authenticated)
document.addEventListener('DOMContentLoaded', function() {
    // Check if user is authenticated by checking if chat link exists
    let chatLink = document.querySelector('a[href="/chat"]');
    if (!chatLink) {
        // Fallback: tìm link có text "Messages"
        const links = document.querySelectorAll('a');
        for (let link of links) {
            if (link.textContent.trim() === 'Messages' || link.getAttribute('href')?.includes('/chat')) {
                chatLink = link;
                break;
            }
        }
    }

    if (chatLink) {
        // Connect to WebSocket for real-time updates (unread count will be sent automatically on connect)
        if (typeof Stomp !== 'undefined' && typeof SockJS !== 'undefined') {
            try {
                // Get current user ID from page
                const currentUserId = parseInt(document.getElementById('currentUserId')?.value ||
                                             document.querySelector('[data-user-id]')?.getAttribute('data-user-id') ||
                                             '0');

                if (currentUserId > 0) {
                    // Connect WebSocket for unread count updates
                    const socket = new SockJS('/ws');
                    navStompClient = Stomp.over(socket);
                    navStompClient.debug = null;

                    navStompClient.connect({}, function(frame) {
                        // Subscribe to unread count updates (real-time)
                        navStompClient.subscribe('/queue/' + currentUserId + '/unread-count', function(message) {
                            const count = JSON.parse(message.body);
                            updateNavBadge(count);
                        });

                        // Request unread count sau khi đã subscribe xong
                        navStompClient.send('/app/chat.unread-count', {}, '');
                    }, function(error) {
                        // Retry connection after 5 seconds
                        setTimeout(function() {
                            if (navStompClient && !navStompClient.connected) {
                                location.reload(); // Simple retry: reload page
                            }
                        }, 5000);
                    });
                }
            } catch (e) {
                console.error('[nav.js] WebSocket error:', e);
            }
        }
    }
});

