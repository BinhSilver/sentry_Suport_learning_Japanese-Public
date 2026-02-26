// Flashcard Search Functionality

document.addEventListener('DOMContentLoaded', function() {
    const searchInput = document.getElementById('searchInput');
    const clearSearchBtn = document.getElementById('clearSearch');
    const myFlashcardsGrid = document.getElementById('myFlashcardsGrid');
    const publicFlashcardsGrid = document.getElementById('publicFlashcardsGrid');

    let searchTimeout;

    // Search input handler
    if (searchInput) {
        searchInput.addEventListener('input', function() {
            const keyword = this.value.trim();

            // Show/hide clear button
            if (clearSearchBtn) {
                clearSearchBtn.style.display = keyword ? 'flex' : 'none';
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

    // Clear search button handler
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

    // Perform search
    async function performSearch(keyword) {
        try {
            const response = await fetch(`/flashcards/api/search?keyword=${encodeURIComponent(keyword)}`, {
                method: 'GET',
                headers: {
                    'Content-Type': 'application/json',
                },
                credentials: 'include'
            });

            const data = await response.json();

            if (data.success) {
                displaySearchResults(data.data);
            } else {
                console.error('Search failed:', data.message);
                showNotification('Tìm kiếm thất bại', 'error');
            }
        } catch (error) {
            console.error('Search error:', error);
            showNotification('Lỗi khi tìm kiếm', 'error');
        }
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
                        <p class="empty-description">Không có flashcard công khai nào khớp với từ khóa "${document.getElementById('searchInput').value}"</p>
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

    // Create flashcard HTML (similar to list.html template)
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
});

// Function to save flashcard from search results
function saveFlashcardFromSearch(flashcardId) {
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
            // Optionally remove the card from search results or update UI
        } else {
            showNotification('Lỗi: ' + data.message, 'error');
        }
    })
    .catch(error => {
        console.error('Save error:', error);
        showNotification('Không thể lưu flashcard', 'error');
    });
}
