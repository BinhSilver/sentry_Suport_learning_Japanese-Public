// Flashcard List JavaScript

// Simple notification function for this file
function showNotification(message, type = 'info') {
    // Create notification element
    const notification = document.createElement('div');
    notification.className = `flashcard-notification flashcard-notification-${type}`;
    notification.textContent = message;

    // Add to body
    document.body.appendChild(notification);

    // Trigger animation
    setTimeout(() => {
        notification.classList.add('show');
    }, 10);

    // Auto remove after 3 seconds
    setTimeout(() => {
        notification.classList.remove('show');
        setTimeout(() => {
            if (notification.parentNode) {
                notification.parentNode.removeChild(notification);
            }
        }, 300);
    }, 3000);
}

document.addEventListener('DOMContentLoaded', function() {
    const searchInput = document.getElementById('searchInput');
    const clearSearchBtn = document.getElementById('clearSearch');
    let searchTimeout;

    // Attach event listeners cho tất cả badge "Đã lưu" có sẵn
    attachUnsaveListeners();

    // i18n texts are set by Thymeleaf inline script

    if (searchInput) {
        searchInput.addEventListener('input', function() {
            const keyword = this.value.trim();

            // Show/hide clear button
            if (clearSearchBtn) {
                clearSearchBtn.style.display = keyword ? 'block' : 'none';
            }

            // Clear previous timeout
            if (searchTimeout) {
                clearTimeout(searchTimeout);
            }

            // Debounce search
            searchTimeout = setTimeout(() => {
                if (keyword.length > 0) {
                    performSearch(keyword);
                } else {
                    clearSearch();
                }
            }, 300);
        });

        // Enter key handler
        searchInput.addEventListener('keypress', function(e) {
            if (e.key === 'Enter') {
                const keyword = this.value.trim();
                if (keyword.length > 0) {
                    performSearch(keyword);
                }
            }
        });
    }

    if (clearSearchBtn) {
        clearSearchBtn.addEventListener('click', function() {
            if (searchInput) {
                searchInput.value = '';
                searchInput.focus();
            }
            clearSearch();
            this.style.display = 'none';
        });
    }
});

// Perform search using API
function performSearch(keyword) {
    fetch(`/flashcards/api/search-public?keyword=${encodeURIComponent(keyword)}`, {
        method: 'GET',
        headers: {
            'Content-Type': 'application/json',
        },
        credentials: 'include'
    })
    .then(response => response.json())
    .then(data => {
        if (data.success) {
            displaySearchResults(data.data);
        } else {
            console.error('Search failed:', data.message);
            showNotification('Tìm kiếm thất bại', 'error');
        }
    })
    .catch(error => {
        console.error('Search error:', error);
        showNotification('Lỗi khi tìm kiếm', 'error');
    });
}

// Display search results
function displaySearchResults(results) {
    // Hide my flashcards section
    const myFlashcardsSection = document.querySelector('.flashcard-section');
    if (myFlashcardsSection) {
        myFlashcardsSection.style.display = 'none';
    }

    // Hide public flashcards section
    const publicFlashcardsSection = document.getElementById('publicFlashcardsSection');
    if (publicFlashcardsSection) {
        publicFlashcardsSection.style.display = 'none';
    }

    // Show search results section
    let searchResultsSection = document.getElementById('searchResultsSection');
    if (!searchResultsSection) {
        searchResultsSection = document.createElement('div');
        searchResultsSection.id = 'searchResultsSection';
        searchResultsSection.className = 'flashcard-section';
        searchResultsSection.innerHTML = `
            <div class="section-header">
                <h2 class="text-xl font-semibold">Kết quả tìm kiếm</h2>
                <span class="section-count" id="searchResultsCount">${results.length} kết quả</span>
            </div>
            <div class="flashcard-grid" id="searchResultsGrid"></div>
        `;

        // Insert after search container
        const searchContainer = document.querySelector('.flashcard-search-container');
        if (searchContainer) {
            searchContainer.insertAdjacentElement('afterend', searchResultsSection);
        }
    } else {
        searchResultsSection.style.display = 'block';
        const countElement = document.getElementById('searchResultsCount');
        if (countElement) {
            countElement.textContent = `${results.length} kết quả`;
        }
    }

    const searchResultsGrid = document.getElementById('searchResultsGrid');
    if (searchResultsGrid) {
        if (results.length === 0) {
            searchResultsGrid.innerHTML = `
                <div class="empty-state">
                    <div class="empty-icon">🔍</div>
                    <h3 class="empty-title">Không tìm thấy kết quả</h3>
                    <p class="empty-description">Không có flashcard công khai nào khớp với từ khóa tìm kiếm</p>
                </div>
            `;
        } else {
            searchResultsGrid.innerHTML = results.map(fc => createFlashcardHTML(fc)).join('');
        }
    }
}

// Clear search and show original content
function clearSearch() {
    // Hide search results
    const searchResultsSection = document.getElementById('searchResultsSection');
    if (searchResultsSection) {
        searchResultsSection.style.display = 'none';
    }

    // Show original sections
    const myFlashcardsSection = document.querySelector('.flashcard-section');
    if (myFlashcardsSection) {
        myFlashcardsSection.style.display = 'block';
    }

    const publicFlashcardsSection = document.getElementById('publicFlashcardsSection');
    if (publicFlashcardsSection) {
        publicFlashcardsSection.style.display = 'block';
    }
}

// Create flashcard HTML for search results
function createFlashcardHTML(fc) {
    const coverImage = fc.coverImage ? `
        <div class="flashcard-card-image">
            <img src="${fc.coverImage}" alt="cover" loading="lazy" />
            <div class="card-overlay"></div>
        </div>
    ` : `
        <div class="flashcard-card-image">
            <div class="card-placeholder">
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <rect x="3" y="3" width="18" height="18" rx="2" ry="2"></rect>
                    <line x1="9" y1="3" x2="9" y2="21"></line>
                    <line x1="3" y1="9" x2="21" y2="9"></line>
                </svg>
            </div>
        </div>
    `;

    return `
        <div class="flashcard-card" data-title="${fc.title}" data-description="${fc.description}">
            ${coverImage}
            <div class="flashcard-card-content">
                <h3 class="flashcard-card-title">${fc.title}</h3>
                <p class="flashcard-card-description">${fc.description ? fc.description.substring(0, 100) + (fc.description.length > 100 ? '...' : '') : ''}</p>
                <div class="flashcard-card-meta">
                    <span class="flashcard-card-count">
                        <svg class="meta-icon" xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                            <rect x="3" y="3" width="18" height="18" rx="2" ry="2"></rect>
                        </svg>
                        <span>${fc.itemCount} thẻ</span>
                    </span>
                    <span class="flashcard-card-badge">
                        <svg class="meta-icon" xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                            <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"></path>
                        </svg>
                        <span>Công khai</span>
                    </span>
                </div>
                <div class="flashcard-card-actions">
                    <a href="/flashcards/${fc.flashcardID}" class="btn btn-secondary btn-sm">Xem</a>
                    <a href="/flashcards/${fc.flashcardID}/study" class="btn btn-primary btn-sm">Học</a>
                    <button type="button" class="btn btn-success btn-sm" onclick="saveFlashcardFromSearch(${fc.flashcardID})">Lưu</button>
                </div>
            </div>
        </div>
    `;
}

function filterCards(container, query) {
    const cards = container.querySelectorAll('.flashcard-card');
    let visibleCount = 0;

    cards.forEach(card => {
        const title = card.dataset.title || '';
        const description = card.dataset.description || '';
        const searchText = (title + ' ' + description).toLowerCase();

        if (searchText.includes(query)) {
            card.style.display = 'flex';
            visibleCount++;
            // Add fade-in animation
            card.style.animation = 'fadeIn 0.3s ease-in';
        } else {
            card.style.display = 'none';
        }
    });

    // Show empty state if no results
    const section = container.closest('.flashcard-section');
    if (section) {
        let emptyState = section.querySelector('.empty-state-search');
        if (visibleCount === 0 && query.length > 0) {
            if (!emptyState) {
                emptyState = document.createElement('div');
                emptyState.className = 'empty-state empty-state-search';
                emptyState.innerHTML = `
                    <div class="empty-icon">🔍</div>
                    <h3 class="empty-title">Không tìm thấy kết quả</h3>
                    <p class="empty-description">Không có flashcard nào khớp với "${query}"</p>
                `;
                section.appendChild(emptyState);
            }
            emptyState.style.display = 'block';
        } else if (emptyState) {
            emptyState.style.display = 'none';
        }
    }
}

function showAllCards(container) {
    const cards = container.querySelectorAll('.flashcard-card');
    cards.forEach(card => {
        card.style.display = 'flex';
        card.style.animation = 'fadeIn 0.3s ease-in';
    });
}

// Xóa flashcard
function deleteFlashcard(button) {
    const flashcardId = button.getAttribute('data-id');
    if (!flashcardId) {
        alert('Không tìm thấy ID flashcard');
        return;
    }

    // Xác nhận trước khi xóa
    if (!confirm('Bạn có chắc chắn muốn xóa flashcard này? Hành động này không thể hoàn tác.')) {
        return;
    }

    // Disable button để tránh double click
    const originalContent = button.innerHTML;
    button.disabled = true;
    button.innerHTML = '<span>Đang xóa...</span>';

    // Gọi API xóa
    fetch(`/flashcards/api/${flashcardId}`, {
        method: 'DELETE',
        headers: {
            'Content-Type': 'application/json'
        }
    })
    .then(response => response.json())
    .then(data => {
        if (data.success) {
            // Hiển thị thông báo thành công
            alert('Xóa flashcard thành công!');
            
            // Kiểm tra xem đang ở trang view hay list
            const isViewPage = window.location.pathname.includes('/flashcards/') && 
                              !window.location.pathname.includes('/study') && 
                              !window.location.pathname.includes('/edit') &&
                              !window.location.pathname.includes('/create');
            
            if (isViewPage) {
                // Nếu đang ở trang view, redirect về trang list
                window.location.href = '/flashcards';
            } else {
                // Nếu đang ở trang list, reload để cập nhật danh sách
                window.location.reload();
            }
        } else {
            alert('Lỗi: ' + (data.message || 'Không thể xóa flashcard'));
            button.disabled = false;
            button.innerHTML = originalContent;
        }
    })
    .catch(error => {
        console.error('Error:', error);
        alert('Đã xảy ra lỗi khi xóa flashcard. Vui lòng thử lại.');
        button.disabled = false;
        button.innerHTML = originalContent;
    });
}

// Save flashcard function
function saveFlashcard(button) {
    const flashcardId = button.getAttribute('data-id');

    fetch(`/flashcards/api/${flashcardId}/save`, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
        },
        credentials: 'include'
    })
    .then(response => response.json())
    .then(data => {
        if (data.success) {
            showNotification('Đã lưu flashcard vào thư viện!', 'success');
            // Optionally disable the button or change its text
            button.disabled = true;
            button.textContent = 'Đã lưu';
        } else {
            showNotification('Lỗi: ' + data.message, 'error');
        }
    })
    .catch(error => {
        console.error('Save error:', error);
        showNotification('Không thể lưu flashcard', 'error');
    });
}

// Save flashcard from search results
function saveFlashcardFromSearch(flashcardId) {
    fetch(`/flashcards/api/${flashcardId}/save`, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
        },
        credentials: 'include'
    })
    .then(response => {
        console.log('Save response:', response);
        console.log('Response status:', response.status);

        // Check if response is HTML (redirect to login)
        const contentType = response.headers.get('content-type');
        if (contentType && contentType.includes('text/html')) {
            throw new Error('Authentication required. Please login first.');
        }

        if (!response.ok) {
            throw new Error(`HTTP error! status: ${response.status}`);
        }

        return response.json();
    })
    .then(data => {
        if (data.success) {
            showNotification('Đã lưu flashcard vào thư viện!', 'success');
            // Cập nhật UI: thay nút "Lưu" thành badge "Đã lưu"
            updateFlashcardCardUI(flashcardId, true);
            // Refresh section "My Flashcards"
            refreshMyFlashcards();
        } else {
            // Nếu đã lưu rồi, cũng cập nhật UI thành "Đã lưu"
            if (data.message && data.message.includes('đã được lưu')) {
                showNotification('Flashcard đã có trong thư viện của bạn!', 'info');
                updateFlashcardCardUI(flashcardId, true);
            } else {
                showNotification('Lỗi: ' + data.message, 'error');
            }
        }
    })
    .catch(error => {
        console.error('Save error:', error);

        if (error.message.includes('Authentication required')) {
            showNotification('Vui lòng đăng nhập để thực hiện thao tác này', 'error');
            // Có thể redirect về trang login
            // window.location.href = '/login';
        } else {
            showNotification('Không thể lưu flashcard', 'error');
        }
    });
}

function unsaveFlashcardFromSearch(flashcardId) {
    console.log('Unsave flashcard:', flashcardId);

    fetch(`/flashcards/api/${flashcardId}/unsave`, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
        },
        credentials: 'include'
    })
    .then(response => {
        console.log('Unsave response:', response);
        console.log('Response status:', response.status);
        console.log('Response content-type:', response.headers.get('content-type'));

        // Check if response is HTML (redirect to login)
        const contentType = response.headers.get('content-type');
        if (contentType && contentType.includes('text/html')) {
            throw new Error('Authentication required. Please login first.');
        }

        if (!response.ok) {
            throw new Error(`HTTP error! status: ${response.status}`);
        }

        return response.json();
    })
    .then(data => {
        console.log('Unsave data:', data);
        if (data.success) {
            showNotification('Đã xóa flashcard khỏi thư viện!', 'success');
            // Cập nhật UI: thay badge "Đã lưu" thành nút "Lưu"
            updateFlashcardCardUI(flashcardId, false);
            // Refresh section "My Flashcards"
            refreshMyFlashcards();
        } else {
            showNotification('Lỗi: ' + data.message, 'error');
        }
    })
    .catch(error => {
        console.error('Unsave error:', error);

        if (error.message.includes('Authentication required')) {
            showNotification('Vui lòng đăng nhập để thực hiện thao tác này', 'error');
            // Có thể redirect về trang login
            // window.location.href = '/login';
        } else {
            showNotification('Không thể xóa flashcard khỏi thư viện', 'error');
        }
    });
}

function attachUnsaveListeners() {
    // Attach event listeners cho tất cả badge "Đã lưu" có sẵn
    const savedBadges = document.querySelectorAll('.badge-saved');
    savedBadges.forEach(badge => {
        const flashcardId = parseInt(badge.getAttribute('data-flashcard-id'));
        if (flashcardId) {
            badge.addEventListener('click', function() {
                unsaveFlashcardFromSearch(flashcardId);
            });
        }
    });
}

function refreshMyFlashcards() {
    // Reload toàn bộ trang để đảm bảo data consistency
    // Đây là cách đơn giản và đáng tin cậy nhất
    location.reload();
}

function updateFlashcardCardUI(flashcardId, isSaved) {
    // Tìm tất cả flashcard cards
    const allCards = document.querySelectorAll('.flashcard-card');

    allCards.forEach(card => {
        // Tìm card actions và card badges trong card này
        const cardActions = card.querySelector('.flashcard-card-actions');
        const cardBadges = card.querySelector('.flashcard-card-badges');

        if (!cardActions) return;

        // Tìm nút save hoặc badge saved (có thể ở cả cardActions và cardBadges)
        const saveButton = cardActions.querySelector('button[onclick*="saveFlashcardFromSearch(' + flashcardId + ')"]');
        const savedBadgeInActions = cardActions.querySelector('.badge-saved[data-flashcard-id="' + flashcardId + '"]');
        const savedBadgeInBadges = cardBadges ? cardBadges.querySelector('.badge-saved[data-flashcard-id="' + flashcardId + '"]') : null;
        const savedBadge = savedBadgeInActions || savedBadgeInBadges;

        if (isSaved && saveButton) {
            // Thay nút "Lưu" thành badge "Đã lưu"
            const badge = document.createElement('span');
            badge.className = 'badge-saved';
            badge.textContent = window.i18nFlashcard ? window.i18nFlashcard.saved : 'Đã lưu';
            badge.setAttribute('data-flashcard-id', flashcardId);
            badge.addEventListener('click', function() {
                const id = parseInt(this.getAttribute('data-flashcard-id'));
                unsaveFlashcardFromSearch(id);
            });

            // Thêm badge vào card actions (theo cấu trúc hiện tại)
            cardActions.appendChild(badge);
            cardActions.removeChild(saveButton);

        } else if (!isSaved && savedBadge) {
            // Thay badge "Đã lưu" thành nút "Lưu"
            const button = document.createElement('button');
            button.type = 'button';
            button.className = 'btn btn-success btn-sm';
            button.setAttribute('onclick', 'saveFlashcardFromSearch(' + flashcardId + ')');
            button.textContent = window.i18nFlashcard ? window.i18nFlashcard.save : 'Lưu';

            // Thêm nút vào card actions và xóa badge
            cardActions.appendChild(button);
            savedBadge.parentNode.removeChild(savedBadge);
        }
    });
}

