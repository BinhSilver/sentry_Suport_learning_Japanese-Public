// Flashcard JavaScript

// Global variables
let currentItemIndex = 0;
let items = [];
let isFlipped = false;
let studyMode = 'study'; // 'study' or 'quiz'
let studyOrder = 'front-first'; // 'front-first' or 'back-first' - chế độ học
let knownItems = [];
let unknownItems = [];
let quizAnswers = []; // Lưu câu trả lời trong quiz mode
let originalItems = []; // Lưu thứ tự gốc để shuffle
let currentQuizQuestion = null; // Lưu câu hỏi quiz hiện tại
let selectedAnswer = null; // Đáp án đã chọn
let isAutoPlay = false; // Trạng thái auto-play
let autoPlayTimer = null; // Timer cho auto-play
let flipTimer = null; // Timer cho việc lật thẻ
let isShuffled = false; // Trạng thái shuffle (đang bật hay tắt)

// Initialize on page load
document.addEventListener('DOMContentLoaded', function() {

    // Check if we're on create/edit page
    const form = document.getElementById('flashcardForm');
    if (form) {
        initializeForm();
    }

    // Check if we're on study page
    const studyContainer = document.querySelector('.study-container');
    if (studyContainer) {
        initializeStudy();
    }

});

// ==========================
// FORM HANDLING (Create/Edit)
// ==========================

function initializeForm() {
    const addItemBtn = document.getElementById('addItemBtn');
    const form = document.getElementById('flashcardForm');
    const itemsContainer = document.getElementById('itemsContainer');
    const titleInput = document.getElementById('title');
    const descriptionInput = document.getElementById('description');
    const coverImageFile = document.getElementById('coverImageFile');
    const coverImageUploadArea = document.getElementById('coverImageUploadArea');
    const submitBtn = document.getElementById('submitBtn');

    // Character count for title
    if (titleInput) {
        const titleCharCount = document.getElementById('titleCharCount');
        titleInput.addEventListener('input', function() {
            if (titleCharCount) {
                titleCharCount.textContent = this.value.length;
            }
        });
        // Initialize count
        if (titleCharCount) {
            titleCharCount.textContent = titleInput.value.length;
        }
    }

    // Character count for description
    if (descriptionInput) {
        const descriptionCharCount = document.getElementById('descriptionCharCount');
        descriptionInput.addEventListener('input', function() {
            if (descriptionCharCount) {
                descriptionCharCount.textContent = this.value.length;
            }
        });
        // Initialize count
        if (descriptionCharCount) {
            descriptionCharCount.textContent = descriptionInput.value.length;
        }
    }

    // Cover image preview
    if (coverImageFile && coverImageUploadArea) {
        setupImagePreview(coverImageFile, coverImageUploadArea, 'coverImagePreview', 'coverImagePreviewImg', 'removeCoverImage');
    }

    // Drag and drop for cover image
    if (coverImageUploadArea) {
        setupDragAndDrop(coverImageUploadArea, coverImageFile);
    }

    // Update items count
    updateItemsCount();

    // Load existing items if in edit mode
    if (typeof existingItems !== 'undefined' && existingItems && existingItems.length > 0) {
        existingItems.forEach((item, index) => {
            addItemToForm(item, index);
        });
    }

    // Add item button (text version)
    const addItemBtnText = document.getElementById('addItemBtnText');
    if (addItemBtnText) {
        addItemBtnText.addEventListener('click', function() {
            addItemToForm();
            updateItemsCount();
        });
    }

    // Import button
    const importBtn = document.getElementById('importBtn');
    if (importBtn) {
        importBtn.addEventListener('click', function() {
            openImportModal();
        });
    }

    // Initialize import modal
    initializeImportModal();

    // Form submission
    if (form) {
        form.addEventListener('submit', function(e) {
            e.preventDefault();
            // Disable và hiển thị loading cho tất cả các nút submit
            const allSubmitBtns = document.querySelectorAll('button[type="submit"]');
            allSubmitBtns.forEach(btn => {
                const btnText = btn.querySelector('.btn-text');
                const btnLoading = btn.querySelector('.btn-loading');
                if (btnText) btnText.style.display = 'none';
                if (btnLoading) btnLoading.style.display = 'flex';
                btn.disabled = true;
            });
            handleFormSubmit();
        });
    }
}

function setupImagePreview(fileInput, uploadArea, previewId, previewImgId, removeBtnId) {
    const preview = document.getElementById(previewId);
    const previewImg = document.getElementById(previewImgId);
    const removeBtn = document.getElementById(removeBtnId);
    const uploadContent = uploadArea.querySelector('.file-upload-content');

    fileInput.addEventListener('change', function(e) {
        const file = e.target.files[0];
        if (file) {
            if (file.size > 5 * 1024 * 1024) {
                alert('File quá lớn! Vui lòng chọn file nhỏ hơn 5MB.');
                fileInput.value = '';
                return;
            }

            const reader = new FileReader();
            reader.onload = function(e) {
                if (previewImg) {
                    previewImg.src = e.target.result;
                }
                if (preview) {
                    preview.style.display = 'block';
                }
                if (uploadContent) {
                    uploadContent.style.display = 'none';
                }
            };
            reader.readAsDataURL(file);
        }
    });

    if (removeBtn) {
        removeBtn.addEventListener('click', function(e) {
            e.preventDefault();
            e.stopPropagation();
            fileInput.value = '';
            if (preview) {
                preview.style.display = 'none';
            }
            if (uploadContent) {
                uploadContent.style.display = 'block';
            }
        });
    }
}

function setupDragAndDrop(uploadArea, fileInput) {
    ['dragenter', 'dragover', 'dragleave', 'drop'].forEach(eventName => {
        uploadArea.addEventListener(eventName, preventDefaults, false);
    });

    function preventDefaults(e) {
        e.preventDefault();
        e.stopPropagation();
    }

    ['dragenter', 'dragover'].forEach(eventName => {
        uploadArea.addEventListener(eventName, () => {
            uploadArea.classList.add('dragover');
        });
    });

    ['dragleave', 'drop'].forEach(eventName => {
        uploadArea.addEventListener(eventName, () => {
            uploadArea.classList.remove('dragover');
        });
    });

    uploadArea.addEventListener('drop', function(e) {
        const dt = e.dataTransfer;
        const files = dt.files;
        if (files.length > 0) {
            fileInput.files = files;
            fileInput.dispatchEvent(new Event('change', { bubbles: true }));
        }
    });
}

function updateItemsCount() {
    const itemsContainer = document.getElementById('itemsContainer');
    const itemsCount = document.getElementById('itemsCount');
    if (itemsContainer && itemsCount) {
        const count = itemsContainer.children.length;
        itemsCount.textContent = count + ' thẻ';
    }
}

function addItemToForm(itemData = null, index = null) {
    const itemsContainer = document.getElementById('itemsContainer');
    if (!itemsContainer) return;

    const itemIndex = index !== null ? index : itemsContainer.children.length;
    const itemDiv = document.createElement('div');
    itemDiv.className = 'flashcard-item';
    itemDiv.dataset.index = itemIndex;

    itemDiv.innerHTML = `
        <div class="flashcard-item-header">
            <span class="flashcard-item-number">${itemIndex + 1}</span>
            <button type="button" class="flashcard-item-remove" onclick="removeItem(this)">
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <polyline points="3 6 5 6 21 6"></polyline>
                    <path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"></path>
                </svg>
                <span>Xóa</span>
            </button>
        </div>
        <div class="flashcard-item-content">
            <div class="flashcard-item-side">
                <label class="flashcard-item-label">Mặt trước *</label>
                <input type="text" name="items[${itemIndex}].frontContent" 
                       value="${itemData?.frontContent || ''}" 
                       class="flashcard-item-input"
                       placeholder="Nhập nội dung mặt trước" required />
            </div>
            <div class="flashcard-item-side">
                <label class="flashcard-item-label">Mặt sau *</label>
                <input type="text" name="items[${itemIndex}].backContent" 
                       value="${itemData?.backContent || ''}" 
                       class="flashcard-item-input"
                       placeholder="Nhập nội dung mặt sau" required />
            </div>
        </div>
        <div class="flashcard-item-options">
            <div class="flashcard-item-option">
                <label>Ảnh (dùng cho cả mặt trước và mặt sau)</label>
                <input type="file" name="itemImage_${itemIndex}" 
                       accept="image/*" class="form-input item-image-input" 
                       data-index="${itemIndex}" />
                <small class="text-slate-400">Hoặc nhập URL:</small>
                <input type="url" name="items[${itemIndex}].imageUrl" 
                       class="form-input mt-2" 
                       placeholder="https://example.com/image.jpg" 
                       value="${itemData?.frontImage || itemData?.backImage || ''}" />
            </div>
            <div class="flashcard-item-option">
                <label>Ghi chú</label>
                <textarea name="items[${itemIndex}].note" rows="2" 
                          placeholder="Ghi chú (tùy chọn)">${itemData?.note || ''}</textarea>
            </div>
        </div>
    `;

    itemsContainer.appendChild(itemDiv);
    updateItemNumbers();
}

function removeItem(button) {
    const itemDiv = button.closest('.flashcard-item');
    if (itemDiv) {
        itemDiv.remove();
        updateItemNumbers();
    }
}

function updateItemNumbers() {
    const items = document.querySelectorAll('.flashcard-item');
    items.forEach((item, index) => {
        const numberSpan = item.querySelector('.flashcard-item-number');
        if (numberSpan) {
            numberSpan.textContent = index + 1;
        }
        // Update name attributes
        const inputs = item.querySelectorAll('input, textarea');
        inputs.forEach(input => {
            const name = input.getAttribute('name');
            if (name) {
                input.setAttribute('name', name.replace(/items\[\d+\]/, `items[${index}]`));
            }
        });
    });
}

// ==========================
// IMPORT DATA MODAL
// ==========================

function initializeImportModal() {
    const importModal = document.getElementById('importModal');
    const closeBtn = document.getElementById('closeImportModal');
    const cancelBtn = document.getElementById('cancelImportBtn');
    const applyBtn = document.getElementById('applyImportBtn');
    const textarea = document.getElementById('importDataTextarea');
    const termDelimiterRadios = document.querySelectorAll('input[name="termDelimiter"]');
    const cardDelimiterRadios = document.querySelectorAll('input[name="cardDelimiter"]');
    const termDelimiterCustom = document.getElementById('termDelimiterCustom');
    const cardDelimiterCustom = document.getElementById('cardDelimiterCustom');

    // Close modal handlers
    if (closeBtn) {
        closeBtn.addEventListener('click', closeImportModal);
    }
    if (cancelBtn) {
        cancelBtn.addEventListener('click', closeImportModal);
    }
    if (importModal) {
        importModal.addEventListener('click', function(e) {
            if (e.target === importModal) {
                closeImportModal();
            }
        });
    }

    // Apply button
    if (applyBtn) {
        applyBtn.addEventListener('click', applyImportData);
    }

    // Update preview when data changes
    if (textarea) {
        textarea.addEventListener('input', updateImportPreview);
    }

    // Show/hide custom delimiter inputs and update placeholder
    termDelimiterRadios.forEach(radio => {
        radio.addEventListener('change', function() {
            if (termDelimiterCustom) {
                termDelimiterCustom.style.display = this.value === 'custom' ? 'block' : 'none';
                if (this.value === 'custom') {
                    termDelimiterCustom.focus();
                }
            }
            updateImportPlaceholder();
            updateImportPreview();
        });
    });

    cardDelimiterRadios.forEach(radio => {
        radio.addEventListener('change', function() {
            if (cardDelimiterCustom) {
                cardDelimiterCustom.style.display = this.value === 'custom' ? 'block' : 'none';
                if (this.value === 'custom') {
                    cardDelimiterCustom.focus();
                }
            }
            updateImportPlaceholder();
            updateImportPreview();
        });
    });

    if (termDelimiterCustom) {
        termDelimiterCustom.addEventListener('input', function() {
            updateImportPlaceholder();
            updateImportPreview();
        });
    }
    if (cardDelimiterCustom) {
        cardDelimiterCustom.addEventListener('input', function() {
            updateImportPlaceholder();
            updateImportPreview();
        });
    }
    
    // Initialize placeholder on modal open
    updateImportPlaceholder();
}

function openImportModal() {
    const importModal = document.getElementById('importModal');
    if (importModal) {
        importModal.classList.add('show');
        document.body.style.overflow = 'hidden';
        // Cập nhật placeholder theo delimiter hiện tại
        updateImportPlaceholder();
        // Focus textarea
        const textarea = document.getElementById('importDataTextarea');
        if (textarea) {
            setTimeout(() => textarea.focus(), 100);
        }
    }
}

function closeImportModal() {
    const importModal = document.getElementById('importModal');
    if (importModal) {
        importModal.classList.remove('show');
        document.body.style.overflow = '';
    }
}

function getTermDelimiter() {
    const selected = document.querySelector('input[name="termDelimiter"]:checked');
    if (!selected) return '\t';
    
    if (selected.value === 'tab') return '\t';
    if (selected.value === 'comma') return ',';
    if (selected.value === 'custom') {
        const custom = document.getElementById('termDelimiterCustom');
        return custom ? custom.value : '\t';
    }
    return '\t';
}

function getCardDelimiter() {
    const selected = document.querySelector('input[name="cardDelimiter"]:checked');
    if (!selected) return '\n';
    
    if (selected.value === 'newline') return '\n';
    if (selected.value === 'semicolon') return ';';
    if (selected.value === 'custom') {
        const custom = document.getElementById('cardDelimiterCustom');
        return custom ? custom.value : '\n';
    }
    return '\n';
}

function getTermDelimiterDisplay() {
    const selected = document.querySelector('input[name="termDelimiter"]:checked');
    if (!selected) return '\t';
    
    if (selected.value === 'tab') return '\t';
    if (selected.value === 'comma') return ',';
    if (selected.value === 'custom') {
        const custom = document.getElementById('termDelimiterCustom');
        return custom ? custom.value : '\t';
    }
    return '\t';
}

function getCardDelimiterDisplay() {
    const selected = document.querySelector('input[name="cardDelimiter"]:checked');
    if (!selected) return '\n';
    
    if (selected.value === 'newline') return '\n';
    if (selected.value === 'semicolon') return ';';
    if (selected.value === 'custom') {
        const custom = document.getElementById('cardDelimiterCustom');
        return custom ? custom.value : '\n';
    }
    return '\n';
}

function updateImportPlaceholder() {
    const textarea = document.getElementById('importDataTextarea');
    if (!textarea) return;
    
    const termDelimiter = getTermDelimiterDisplay();
    const cardDelimiter = getCardDelimiterDisplay();
    
    // Tạo format mẫu: "Từ 1[termDelimiter]Định nghĩa 1[cardDelimiter]Từ 2[termDelimiter]Định nghĩa 2[cardDelimiter]Từ 3[termDelimiter]Định nghĩa 3"
    const example1 = `Từ 1${termDelimiter}Định nghĩa 1`;
    const example2 = `Từ 2${termDelimiter}Định nghĩa 2`;
    const example3 = `Từ 3${termDelimiter}Định nghĩa 3`;
    
    // Nếu card delimiter là newline, dùng \n, nếu không thì hiển thị ký tự
    let placeholder;
    if (cardDelimiter === '\n') {
        placeholder = `${example1}\n${example2}\n${example3}`;
    } else {
        placeholder = `${example1}${cardDelimiter}${example2}${cardDelimiter}${example3}`;
    }
    
    textarea.placeholder = placeholder;
}

function parseImportData() {
    const textarea = document.getElementById('importDataTextarea');
    if (!textarea || !textarea.value.trim()) {
        return [];
    }

    const data = textarea.value.trim();
    const cardDelimiter = getCardDelimiter();
    const termDelimiter = getTermDelimiter();

    // Split by card delimiter
    const cards = data.split(cardDelimiter);
    
    const parsedCards = [];
    cards.forEach(card => {
        card = card.trim();
        if (!card) return;
        
        // Split by term delimiter
        const parts = card.split(termDelimiter);
        if (parts.length >= 2) {
            parsedCards.push({
                frontContent: parts[0].trim(),
                backContent: parts.slice(1).join(termDelimiter).trim()
            });
        } else if (parts.length === 1) {
            // If only one part, use it as both front and back
            parsedCards.push({
                frontContent: parts[0].trim(),
                backContent: parts[0].trim()
            });
        }
    });

    return parsedCards;
}

function updateImportPreview() {
    const previewContent = document.getElementById('importPreviewContent');
    const previewCount = document.getElementById('previewCount');
    const parsedCards = parseImportData();

    if (previewCount) {
        previewCount.textContent = parsedCards.length;
    }

    if (previewContent) {
        if (parsedCards.length === 0) {
            previewContent.innerHTML = '<p class="import-preview-empty">Không có nội dung để xem trước</p>';
        } else {
            let html = '<div class="import-preview-list">';
            parsedCards.forEach((card, index) => {
                html += `
                    <div class="import-preview-item">
                        <div class="import-preview-item-header">Thẻ ${index + 1}</div>
                        <div class="import-preview-item-content">
                            <div class="import-preview-term"><strong>Mặt trước:</strong> ${escapeHtml(card.frontContent)}</div>
                            <div class="import-preview-definition"><strong>Mặt sau:</strong> ${escapeHtml(card.backContent)}</div>
                        </div>
                    </div>
                `;
            });
            html += '</div>';
            previewContent.innerHTML = html;
        }
    }
}

function escapeHtml(text) {
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}

function applyImportData() {
    const parsedCards = parseImportData();
    
    if (parsedCards.length === 0) {
        alert('Không có dữ liệu để nhập. Vui lòng nhập dữ liệu vào ô textarea.');
        return;
    }

    // Clear existing items
    const itemsContainer = document.getElementById('itemsContainer');
    if (itemsContainer) {
        itemsContainer.innerHTML = '';
    }

    // Add parsed cards
    parsedCards.forEach((card, index) => {
        addItemToForm({
            frontContent: card.frontContent,
            backContent: card.backContent,
            frontImage: '',
            backImage: '',
            note: ''
        }, index);
    });

    updateItemsCount();
    closeImportModal();
    
    // Show success notification
    showNotification(`Đã nhập ${parsedCards.length} thẻ thành công!`, 'success');
}

async function handleFormSubmit() {
    const form = document.getElementById('flashcardForm');
    
    // Build request object
    const request = {
        title: document.getElementById('title').value,
        description: document.getElementById('description').value,
        isPublic: document.getElementById('isPublic').checked,
        coverImage: null, // URL ảnh đã bị xóa, chỉ dùng file upload
        items: []
    };

    // Collect items
    const itemDivs = document.querySelectorAll('.flashcard-item');
    itemDivs.forEach((itemDiv, index) => {
        const frontContentInput = itemDiv.querySelector(`input[name="items[${index}].frontContent"]`);
        const backContentInput = itemDiv.querySelector(`input[name="items[${index}].backContent"]`);
        const imageUrlInput = itemDiv.querySelector(`input[name="items[${index}].imageUrl"]`);
        const noteTextarea = itemDiv.querySelector(`textarea[name="items[${index}].note"]`);
        
        const item = {
            frontContent: frontContentInput ? frontContentInput.value : '',
            backContent: backContentInput ? backContentInput.value : '',
            frontImage: imageUrlInput ? imageUrlInput.value : null,
            backImage: imageUrlInput ? imageUrlInput.value : null, // Dùng cùng 1 ảnh
            note: noteTextarea ? noteTextarea.value : null,
            orderIndex: index
        };
        request.items.push(item);
    });

    // Validate
    if (!request.title || request.title.trim() === '') {
        alert('Vui lòng nhập tiêu đề');
        return;
    }

    if (request.items.length === 0) {
        alert('Vui lòng thêm ít nhất một thẻ flashcard');
        return;
    }

    // Check if edit mode
    const flashcardId = document.getElementById('flashcardId');
    const isEdit = flashcardId && flashcardId.value;

    const url = isEdit 
        ? `/flashcards/api/${flashcardId.value}`
        : '/flashcards/api/create';
    
    const method = isEdit ? 'PUT' : 'POST';

    try {
        // Create FormData
        const formData = new FormData();
        formData.append('data', JSON.stringify(request));

        // Add cover image file if exists
        const coverImageFile = document.getElementById('coverImageFile');
        if (coverImageFile && coverImageFile.files.length > 0) {
            formData.append('coverImageFile', coverImageFile.files[0]);
        }

        // Add item images
        const itemImageInputs = document.querySelectorAll('.item-image-input');
        itemImageInputs.forEach((input, idx) => {
            if (input.files.length > 0) {
                formData.append('itemImages', input.files[0]);
            }
        });

        const response = await fetch(url, {
            method: method,
            body: formData,
            credentials: 'include' // Quan trọng: gửi cookies (JWT token)
        });

        // Kiểm tra response status và Content-Type trước khi parse JSON
        const contentType = response.headers.get('content-type');
        
        if (!response.ok) {
            // Nếu response không OK, có thể là redirect hoặc error
            if (contentType && contentType.includes('text/html')) {
                // Redirect đến login page (HTML response)
                alert('Bạn cần đăng nhập để thực hiện thao tác này');
                window.location.href = '/login';
                return;
            }
            
            // Thử parse JSON error message
            try {
                const errorData = await response.json();
                throw new Error(errorData.message || `HTTP ${response.status}: ${response.statusText}`);
            } catch (e) {
                if (e instanceof Error && e.message.includes('HTTP')) {
                    throw e;
                }
                throw new Error(`HTTP ${response.status}: ${response.statusText}`);
            }
        }

        // Kiểm tra Content-Type trước khi parse JSON
        if (!contentType || !contentType.includes('application/json')) {
            const text = await response.text();
            console.error('Expected JSON but got:', contentType, text.substring(0, 200));
            
            // Nếu là HTML response (redirect đến login)
            if (text.includes('<!DOCTYPE') || text.includes('<html') || text.includes('login')) {
                alert('Bạn cần đăng nhập để thực hiện thao tác này');
                window.location.href = '/login';
                return;
            }
            
            throw new Error('Server returned non-JSON response');
        }

        const data = await response.json();
        
        if (data.success) {
            window.location.href = `/flashcards/${data.data.flashcardID}`;
        } else {
            alert('Lỗi: ' + (data.message || 'Unknown error'));
            // Enable lại tất cả các nút submit
            const allSubmitBtns = document.querySelectorAll('button[type="submit"]');
            allSubmitBtns.forEach(btn => {
                const btnText = btn.querySelector('.btn-text');
                const btnLoading = btn.querySelector('.btn-loading');
                if (btnText) btnText.style.display = '';
                if (btnLoading) btnLoading.style.display = 'none';
                btn.disabled = false;
            });
        }
    } catch (error) {
        console.error('Error:', error);
        alert('Đã xảy ra lỗi khi lưu flashcard: ' + (error.message || 'Unknown error'));
        // Enable lại tất cả các nút submit
        const allSubmitBtns = document.querySelectorAll('button[type="submit"]');
        allSubmitBtns.forEach(btn => {
            const btnText = btn.querySelector('.btn-text');
            const btnLoading = btn.querySelector('.btn-loading');
            if (btnText) btnText.style.display = '';
            if (btnLoading) btnLoading.style.display = 'none';
            btn.disabled = false;
        });
    }
}

// ==========================
// TEXT-TO-SPEECH FUNCTIONS
// ==========================

// Hàm kiểm tra xem text có phải tiếng Nhật không
function isJapaneseText(text) {
    if (!text) return false;

    // Kiểm tra ký tự Hiragana (3040-309F), Katakana (30A0-30FF), Kanji (4E00-9FAF)
    const japaneseRegex = /[\u3040-\u309F\u30A0-\u30FF\u4E00-\u9FAF]/;
    return japaneseRegex.test(text);
}

// Hàm kiểm tra xem thẻ có thể đọc được không
function canReadCard(cardText) {
    return cardText && cardText.trim() && isJapaneseText(cardText);
}

// Hàm đọc nội dung thẻ hiện tại
function readCurrentCard() {
    const item = items[currentItemIndex];
    const isFlipped = document.getElementById('studyCard').classList.contains('flipped');

    // Lấy text của mặt đang hiển thị
    const currentText = isFlipped ? item.backContent : item.frontContent;

    if (!currentText || !canReadCard(currentText)) return;

    // Kiểm tra ResponsiveVoice có sẵn không
    if (window.responsiveVoice && typeof responsiveVoice.speak === 'function') {
        // Phát giọng nói tiếng Nhật
        responsiveVoice.speak(currentText, 'Japanese Female', {
            rate: 1.0,
            pitch: 1.0,
            volume: 1.0,
            onstart: () => {
                console.log('Đang phát giọng nói...');
                // Có thể thêm hiệu ứng visual khi đang phát
            },
            onend: () => {
                console.log('Đã phát xong.');
                // Có thể xóa hiệu ứng visual
            },
            onerror: (error) => {
                console.error('Lỗi khi phát giọng nói:', error);
                showNotification('Không thể đọc từ này', 'error');
            }
        });
    } else {
        console.warn('ResponsiveVoice chưa sẵn sàng');
        showNotification('Tính năng đọc chưa sẵn sàng. Vui lòng thử lại sau.', 'warning');
    }
}

// ==========================
// STUDY MODE
// ==========================

function initializeStudy() {
    if (typeof flashcardData === 'undefined' || !flashcardData || !flashcardData.items) {
        console.error('Flashcard data not found');
        return;
    }

    items = flashcardData.items || [];
    originalItems = [...items]; // Lưu thứ tự gốc
    currentItemIndex = 0;
    isFlipped = false;
    knownItems = [];
    unknownItems = [];
    quizAnswers = [];

    if (items.length === 0) {
        alert('Flashcard này chưa có thẻ nào');
        return;
    }

    // Kiểm tra query parameter để tự động chuyển sang quiz mode
    const urlParams = new URLSearchParams(window.location.search);
    if (urlParams.get('mode') === 'quiz') {
        studyMode = 'quiz';
        // Shuffle items cho quiz mode
        shuffleItems();
    }

    // Initialize UI - hiển thị đúng card theo mode
    const studyCardContainer = document.getElementById('studyCardContainer');
    const quizCardContainer = document.getElementById('quizCardContainer');
    
    if (studyMode === 'quiz') {
        if (studyCardContainer) studyCardContainer.style.display = 'none';
        if (quizCardContainer) quizCardContainer.style.display = 'block';
        updateQuizCard();

        // Cập nhật active state của buttons
        const quizModeBtnHeader = document.getElementById('quizModeBtnHeader');
        const learnBtn = document.querySelector('.learning-mode-btn[data-mode="learn"]');
        const testBtn = document.querySelector('.learning-mode-btn[data-mode="test"]');
        if (quizModeBtnHeader) quizModeBtnHeader.classList.add('active');
        if (learnBtn) learnBtn.classList.remove('active');
        if (testBtn) testBtn.classList.add('active');

        // Ẩn nút chuyển đổi thứ tự học trong quiz mode
        const studyOrderToggle = document.getElementById('studyOrderToggle');
        if (studyOrderToggle) {
            studyOrderToggle.style.display = 'none';
            studyOrderToggle.style.visibility = 'hidden';
        }

        // Ẩn nút đọc trong quiz mode
        const cardReadBtn = document.getElementById('cardReadBtn');
        if (cardReadBtn) cardReadBtn.style.display = 'none';
    } else {
        if (studyCardContainer) studyCardContainer.style.display = 'block';
        if (quizCardContainer) quizCardContainer.style.display = 'none';
        updateStudyCard();

        // Cập nhật active state của buttons
        const quizModeBtnHeader = document.getElementById('quizModeBtnHeader');
        const learnBtn = document.querySelector('.learning-mode-btn[data-mode="learn"]');
        const testBtn = document.querySelector('.learning-mode-btn[data-mode="test"]');
        if (quizModeBtnHeader) quizModeBtnHeader.classList.remove('active');
        if (learnBtn) learnBtn.classList.add('active');
        if (testBtn) testBtn.classList.remove('active');

        // Hiển thị nút chuyển đổi thứ tự học trong study mode
        const studyOrderToggle = document.getElementById('studyOrderToggle');
        if (studyOrderToggle) {
            studyOrderToggle.style.display = 'flex';
            studyOrderToggle.style.visibility = 'visible';
        }

        // Hiển thị nút đọc trong study mode (sẽ được kiểm tra trong updateStudyCard)
        // Không cần set display ở đây vì updateStudyCard sẽ xử lý
    }
    updateProgress();

    // Event listeners
    const flipBtn = document.getElementById('flipBtn');
    const knowBtn = document.getElementById('knowBtn');
    const dontKnowBtn = document.getElementById('dontKnowBtn');
    const nextBtn = document.getElementById('nextBtn');
    const studyModeBtn = document.getElementById('studyModeBtn');
    const quizModeBtn = document.getElementById('quizModeBtn');

    if (flipBtn) {
        flipBtn.addEventListener('click', flipCard);
    }

    if (knowBtn) {
        knowBtn.addEventListener('click', () => markAsKnown());
    }

    if (dontKnowBtn) {
        dontKnowBtn.addEventListener('click', () => markAsUnknown());
    }

    if (nextBtn) {
        nextBtn.addEventListener('click', nextCard);
    }

    if (studyModeBtn) {
        studyModeBtn.addEventListener('click', () => setStudyMode('study'));
    }

    if (quizModeBtn) {
        quizModeBtn.addEventListener('click', () => setStudyMode('quiz'));
    }

    // Learning mode buttons
    const learningModeBtns = document.querySelectorAll('.learning-mode-btn');
    learningModeBtns.forEach(btn => {
        btn.addEventListener('click', function() {
            const mode = this.dataset.mode;

            // Handle study order toggle separately
            if (this.id === 'studyOrderToggle') {
                toggleStudyOrder();
                return;
            }

            // Remove active from all
            learningModeBtns.forEach(b => b.classList.remove('active'));
            // Add active to clicked
            this.classList.add('active');

            if (mode === 'test') {
                setStudyMode('quiz');
            } else if (mode === 'learn') {
                setStudyMode('study');
            }
        });
    });

    // Study order toggle button
    const studyOrderToggle = document.getElementById('studyOrderToggle');
    if (studyOrderToggle) {
        studyOrderToggle.addEventListener('click', toggleStudyOrder);
    }

    // Quiz mode button in header
    const quizModeBtnHeader = document.getElementById('quizModeBtnHeader');
    if (quizModeBtnHeader) {
        quizModeBtnHeader.addEventListener('click', () => {
            setStudyMode('quiz');
            // Update active state
            learningModeBtns.forEach(b => b.classList.remove('active'));
            quizModeBtnHeader.classList.add('active');
        });
    }

    // Keyboard shortcuts
    document.addEventListener('keydown', function(e) {
        if (studyMode === 'quiz') {
            // Trong quiz mode, chỉ dùng arrow keys để điều hướng
            if (e.key === 'ArrowRight') {
                e.preventDefault();
                // Cho phép chuyển, nếu chưa chọn sẽ tự động chọn đáp án sai
                nextCard();
            }
            // Không có shortcut khác trong quiz mode
            return;
        }

        // Study mode shortcuts
        if (e.key === ' ' || e.key === 'Enter') {
            e.preventDefault();
            // Space/Enter: chỉ để lật thẻ
            flipCard();
        } else if (e.key === 'ArrowRight') {
            e.preventDefault();
            // Arrow Right: chuyển sang thẻ tiếp theo
            nextCard();
        } else if (e.key === 'ArrowLeft') {
            e.preventDefault();
            // Arrow Left: quay lại thẻ trước
            previousCard();
        }
    });

    // Click card to flip
    const studyCardInner = document.querySelector('.study-card-inner');
    if (studyCardInner) {
        studyCardInner.addEventListener('click', function(e) {
            if (studyMode === 'study') {
                flipCard();
            }
        });
    }

    // Shuffle button
    const shuffleBtn = document.getElementById('shuffleBtn');
    if (shuffleBtn) {
        shuffleBtn.addEventListener('click', function() {
            toggleShuffle();
        });
    }

    // Play button (Auto-play)
    const playBtn = document.getElementById('playBtn');
    if (playBtn) {
        playBtn.addEventListener('click', function() {
            toggleAutoPlay();
        });
    }

    // Fullscreen button
    const fullscreenBtn = document.getElementById('fullscreenBtn');
    if (fullscreenBtn) {
        fullscreenBtn.addEventListener('click', function() {
            toggleFullscreen();
        });
    }

    // Read button for text-to-speech
    const cardReadBtn = document.getElementById('cardReadBtn');

    if (cardReadBtn) {
        cardReadBtn.addEventListener('click', (e) => {
            e.stopPropagation(); // Ngăn không lật thẻ
            readCurrentCard();
        });
    }
}

function updateStudyCard() {
    if (currentItemIndex >= items.length) {
        showCompletion();
        return;
    }

    const item = items[currentItemIndex];
    const frontContent = document.getElementById('frontContent');
    const backContent = document.getElementById('backContent');
    const frontImage = document.getElementById('frontImage');
    const backImage = document.getElementById('backImage');
    const cardReadBtn = document.getElementById('cardReadBtn');
    const studyCard = document.getElementById('studyCard');

    // Set content text - đảm bảo cả mặt trước và mặt sau đều có nội dung
    if (frontContent) {
        frontContent.textContent = item.frontContent || '';
        frontContent.style.display = item.frontContent ? 'block' : 'none';
    }
    if (backContent) {
        // Luôn set nội dung mặt sau, kể cả khi chưa flip
        const backText = item.backContent || '';
        backContent.textContent = backText;
        backContent.innerHTML = backText; // Dùng innerHTML để đảm bảo
        backContent.style.display = backText ? 'block' : 'none';

        // Debug log để kiểm tra
        console.log('updateStudyCard - backContent:', {
            index: currentItemIndex,
            itemBackContent: item.backContent,
            elementText: backContent.textContent,
            elementInnerHTML: backContent.innerHTML,
            elementDisplay: backContent.style.display,
            elementExists: !!backContent
        });
    }

    // Handle front image
    if (frontImage) {
        if (item.frontImage) {
            frontImage.src = item.frontImage;
            frontImage.style.display = 'block';
            if (frontContent) {
                frontContent.style.display = item.frontContent ? 'block' : 'none';
            }
        } else {
            frontImage.style.display = 'none';
            if (frontContent) {
                frontContent.style.display = item.frontContent ? 'block' : 'none';
            }
        }
    } else {
        if (frontContent) {
            frontContent.style.display = item.frontContent ? 'block' : 'none';
        }
    }

    // Đảm bảo frontContent luôn có nội dung
    if (frontContent && !frontContent.textContent && item.frontContent) {
        frontContent.textContent = item.frontContent;
    }

    // Handle back image
    if (backImage) {
        if (item.backImage) {
            backImage.src = item.backImage;
            backImage.style.display = 'block';
        } else {
            backImage.style.display = 'none';
        }
    }

    // Đảm bảo backContent luôn có nội dung (đã set ở trên, nhưng double check)
    if (backContent) {
        if (!backContent.textContent && item.backContent) {
            backContent.textContent = item.backContent;
        }
        // Đảm bảo display đúng
        backContent.style.display = item.backContent ? 'block' : 'none';
    }

    // Reset flip state dựa trên study order
    // front-first: mặc định hiển thị front (isFlipped = false)
    // back-first: mặc định hiển thị back (isFlipped = false nhưng hiển thị mặt sau)
    isFlipped = false;
    if (studyCard) {
        if (studyOrder === 'back-first') {
            // Trong chế độ back-first, mặc định hiển thị mặt sau
            studyCard.classList.add('flipped');
        } else {
            // Trong chế độ front-first, mặc định hiển thị mặt trước
            studyCard.classList.remove('flipped');
        }
    }

    // Debug: log để kiểm tra (có thể bỏ sau khi test xong)
    console.log('Update card:', {
        index: currentItemIndex,
        studyOrder: studyOrder,
        isFlipped: isFlipped,
        frontContent: item.frontContent,
        backContent: item.backContent,
        frontImage: item.frontImage,
        backImage: item.backImage
    });

    // Kiểm tra và hiển thị nút đọc cho nội dung đang hiển thị
    if (cardReadBtn) {
        const isFlipped = studyCard.classList.contains('flipped');
        const currentText = isFlipped ? item.backContent : item.frontContent;

        if (canReadCard(currentText)) {
            cardReadBtn.style.display = 'flex';
        } else {
            cardReadBtn.style.display = 'none';
        }
    }

    // Update buttons
    updateStudyButtons();
}

function updateQuizCard() {
    if (currentItemIndex >= items.length) {
        showCompletion();
        return;
    }

    const currentItem = items[currentItemIndex];
    selectedAnswer = null;

    // Random chọn hiển thị term (front) hoặc definition (back)
    const showTerm = Math.random() < 0.5;
    
    const question = {
        type: showTerm ? 'term' : 'definition',
        question: showTerm ? currentItem.frontContent : currentItem.backContent,
        correctAnswer: showTerm ? currentItem.backContent : currentItem.frontContent,
        itemIndex: currentItemIndex
    };

    currentQuizQuestion = question;

    // Tạo 4 đáp án: 1 đúng + 3 sai
    const options = [question.correctAnswer];
    
    // Lấy 3 đáp án sai từ các item khác
    const otherItems = items.filter((item, idx) => idx !== currentItemIndex);
    const shuffledOthers = [...otherItems].sort(() => Math.random() - 0.5);
    
    for (let i = 0; i < Math.min(3, shuffledOthers.length); i++) {
        const wrongAnswer = showTerm ? shuffledOthers[i].backContent : shuffledOthers[i].frontContent;
        if (wrongAnswer && wrongAnswer !== question.correctAnswer) {
            options.push(wrongAnswer);
        }
    }

    // Nếu chưa đủ 4 đáp án, thêm các đáp án từ chính item đó
    while (options.length < 4) {
        const fallback = showTerm ? currentItem.backContent : currentItem.frontContent;
        if (fallback && !options.includes(fallback)) {
            options.push(fallback);
        } else {
            options.push('Không có đáp án');
        }
    }

    // Shuffle đáp án
    const shuffledOptions = options.sort(() => Math.random() - 0.5);

    // Cập nhật UI
    const quizType = document.getElementById('quizType');
    const quizTerm = document.getElementById('quizTerm');
    const quizOptions = document.getElementById('quizOptions');
    const dontKnowLink = document.getElementById('dontKnowLink');

    if (quizType) {
        quizType.textContent = showTerm ? 'Thuật ngữ' : 'Định nghĩa';
    }

    if (quizTerm) {
        quizTerm.textContent = question.question || '';
    }

    if (quizOptions) {
        quizOptions.innerHTML = '';
        shuffledOptions.forEach((option, index) => {
            const optionBtn = document.createElement('button');
            optionBtn.className = 'quiz-option';
            optionBtn.textContent = option;
            optionBtn.dataset.answer = option;
            optionBtn.dataset.isCorrect = (option === question.correctAnswer) ? 'true' : 'false';
            optionBtn.addEventListener('click', () => selectQuizAnswer(optionBtn, option === question.correctAnswer));
            quizOptions.appendChild(optionBtn);
        });
    }

    if (dontKnowLink) {
        dontKnowLink.addEventListener('click', (e) => {
            e.preventDefault();
            markAsUnknown();
        });
    }
}

function selectQuizAnswer(button, isCorrect) {
    if (selectedAnswer !== null) return; // Đã chọn rồi

    selectedAnswer = button.dataset.answer;
    const allOptions = document.querySelectorAll('.quiz-option');
    
    // Disable tất cả các nút
    allOptions.forEach(opt => {
        opt.disabled = true;
        opt.style.cursor = 'not-allowed';
    });

    // Highlight đáp án đã chọn
    if (isCorrect) {
        button.classList.add('quiz-option-correct');
        knownItems.push(currentItemIndex);
        quizAnswers.push({ index: currentItemIndex, answer: 'correct' });
    } else {
        button.classList.add('quiz-option-incorrect');
        // Highlight đáp án đúng
        allOptions.forEach(opt => {
            if (opt.dataset.isCorrect === 'true') {
                opt.classList.add('quiz-option-correct');
            }
        });
        unknownItems.push(currentItemIndex);
        quizAnswers.push({ index: currentItemIndex, answer: 'incorrect' });
    }

    // Tự động chuyển sang câu tiếp theo sau 1.5 giây
    setTimeout(() => {
        nextCard();
    }, 1500);
}

function autoSelectWrongAnswer() {
    if (selectedAnswer !== null || !currentQuizQuestion) return; // Đã chọn rồi hoặc không có câu hỏi

    const allOptions = document.querySelectorAll('.quiz-option');
    if (allOptions.length === 0) return;

    // Tìm đáp án sai đầu tiên (không phải đáp án đúng)
    let wrongOption = null;
    for (let i = 0; i < allOptions.length; i++) {
        const option = allOptions[i];
        if (option.dataset.isCorrect === 'false') {
            wrongOption = option;
            break;
        }
    }

    // Nếu không tìm thấy đáp án sai, chọn đáp án đầu tiên
    if (!wrongOption && allOptions.length > 0) {
        wrongOption = allOptions[0];
    }

    if (wrongOption) {
        // Tự động chọn đáp án sai
        selectedAnswer = wrongOption.dataset.answer;
        
        // Disable tất cả các nút
        allOptions.forEach(opt => {
            opt.disabled = true;
            opt.style.cursor = 'not-allowed';
        });

        // Highlight đáp án sai đã chọn
        wrongOption.classList.add('quiz-option-incorrect');
        
        // Highlight đáp án đúng
        allOptions.forEach(opt => {
            if (opt.dataset.isCorrect === 'true') {
                opt.classList.add('quiz-option-correct');
            }
        });

        // Ghi nhận kết quả
        unknownItems.push(currentItemIndex);
        quizAnswers.push({ index: currentItemIndex, answer: 'incorrect' });

        // Tự động chuyển sang câu tiếp theo sau 1.5 giây
        setTimeout(() => {
            nextCard();
        }, 1500);
    }
}

function flipCard() {
    // Trong chế độ quiz, chỉ cho phép lật một lần (không cho lật lại)
    if (studyMode === 'quiz' && isFlipped) {
        return; // Không cho lật lại trong quiz mode
    }

    // Nếu người dùng chủ động lật thẻ trong auto-play mode, reset timer
    if (isAutoPlay && studyMode === 'study') {
        // Clear tất cả timers
        if (flipTimer) {
            clearTimeout(flipTimer);
            flipTimer = null;
        }
        if (autoPlayTimer) {
            clearTimeout(autoPlayTimer);
            autoPlayTimer = null;
        }

        // Logic timer sẽ được xử lý sau khi toggle isFlipped
    }

    // Toggle flip state
    isFlipped = !isFlipped;
    const studyCard = document.getElementById('studyCard');

    if (!studyCard) return;

    // Toggle class để CSS handle display
    if (isFlipped) {
        studyCard.classList.add('flipped');

        // Đảm bảo nội dung mặt sau được cập nhật
        if (items[currentItemIndex]) {
            const item = items[currentItemIndex];
            const backContent = document.getElementById('backContent');
            const backImage = document.getElementById('backImage');

            // Update back content text
            if (backContent) {
                const backText = item.backContent || '';
                backContent.textContent = backText;
                backContent.innerHTML = backText; // Dùng cả innerHTML
                backContent.style.display = backText ? 'block' : 'none';

                // Debug log
                console.log('flipCard - backContent updated:', {
                    text: backText,
                    elementText: backContent.textContent,
                    elementDisplay: backContent.style.display,
                    isFlipped: isFlipped
                });
            }

            // Update back image
            if (backImage) {
                if (item.backImage) {
                    backImage.src = item.backImage;
                    backImage.style.display = 'block';
                } else {
                    backImage.style.display = 'none';
                }
            }
        }
    } else {
        studyCard.classList.remove('flipped');
    }

    // Logic auto-play dựa trên study order
    if (isAutoPlay && studyMode === 'study') {
        if (studyOrder === 'front-first') {
            // Trong front-first: lật sang back -> chuyển thẻ tiếp theo
            // lật lại front -> lật lại back
            if (isFlipped) {
                // Vừa lật sang back, set timer chuyển thẻ tiếp theo
                if (autoPlayTimer) {
                    clearTimeout(autoPlayTimer);
                }
                autoPlayTimer = setTimeout(function() {
                    if (isAutoPlay && currentItemIndex < items.length) {
                        autoPlayTimer = null;
                        nextCard();
                    }
                }, 5000);
            } else {
                // Vừa lật lại front, set timer lật lại back
                if (flipTimer) {
                    clearTimeout(flipTimer);
                }
                flipTimer = setTimeout(function() {
                    if (isAutoPlay && !isFlipped && currentItemIndex < items.length) {
                        flipCard();
                    }
                }, 5000);
            }
        } else { // back-first
            // Trong back-first: lật sang front -> chuyển thẻ tiếp theo
            // lật lại back -> lật lại front
            if (isFlipped) {
                // Vừa lật sang front, set timer chuyển thẻ tiếp theo
                if (autoPlayTimer) {
                    clearTimeout(autoPlayTimer);
                }
                autoPlayTimer = setTimeout(function() {
                    if (isAutoPlay && currentItemIndex < items.length) {
                        autoPlayTimer = null;
                        nextCard();
                    }
                }, 5000);
            } else {
                // Vừa lật lại back, set timer lật lại front
                if (flipTimer) {
                    clearTimeout(flipTimer);
                }
                flipTimer = setTimeout(function() {
                    if (isAutoPlay && !isFlipped && currentItemIndex < items.length) {
                        flipCard();
                    }
                }, 5000);
            }
        }
    }

    updateStudyButtons();

    // Cập nhật nút đọc sau khi lật thẻ
    if (items[currentItemIndex]) {
        const item = items[currentItemIndex];
        const cardReadBtn = document.getElementById('cardReadBtn');
        const currentText = isFlipped ? item.backContent : item.frontContent;

        if (cardReadBtn) {
            if (canReadCard(currentText)) {
                cardReadBtn.style.display = 'flex';
            } else {
                cardReadBtn.style.display = 'none';
            }
        }
    }
}

function markAsKnown() {
    if (currentItemIndex < items.length) {
        knownItems.push(currentItemIndex);
        if (studyMode === 'quiz') {
            quizAnswers.push({ index: currentItemIndex, answer: 'known' });
        }
        nextCard();
    }
}

function markAsUnknown() {
    if (currentItemIndex < items.length) {
        unknownItems.push(currentItemIndex);
        if (studyMode === 'quiz') {
            quizAnswers.push({ index: currentItemIndex, answer: 'unknown' });
        }
        nextCard();
    }
}

function nextCard() {
    // Nếu người dùng chủ động chuyển thẻ trong auto-play mode, reset timer
    if (isAutoPlay && studyMode === 'study') {
        // Clear tất cả timers để reset bộ đếm
        if (flipTimer) {
            clearTimeout(flipTimer);
            flipTimer = null;
        }
        if (autoPlayTimer) {
            clearTimeout(autoPlayTimer);
            autoPlayTimer = null;
        }
    }
    
    // Trong chế độ quiz, nếu chưa chọn đáp án thì tự động chọn đáp án sai
    if (studyMode === 'quiz') {
        if (selectedAnswer === null) {
            // Tự động chọn đáp án sai cho câu hỏi này
            autoSelectWrongAnswer();
            // Sau khi tự động chọn, đợi một chút để hiển thị kết quả rồi mới chuyển
            return; // Hàm autoSelectWrongAnswer sẽ tự động gọi nextCard() sau khi hiển thị kết quả
        }
    }

    // Chuyển sang thẻ tiếp theo
    currentItemIndex++;
    if (currentItemIndex >= items.length) {
        stopAutoPlay(); // Dừng auto-play khi hoàn thành
        showCompletion();
    } else {
        // Reset trạng thái
        isFlipped = false;
        selectedAnswer = null;

        if (studyMode === 'quiz') {
            updateQuizCard();
        } else {
            updateStudyCard();
        }
        updateProgress();
        
        // Nếu đang auto-play, tiếp tục chu kỳ (sau khi đã clear timers ở trên)
        // Chỉ start cycle nếu không có timer nào đang chạy (tránh duplicate khi gọi từ auto-play timer)
        if (isAutoPlay && studyMode === 'study' && !flipTimer && !autoPlayTimer) {
            startAutoPlayCycle();
        }
    }
}

function previousCard() {
    // Trong quiz mode, không cho quay lại
    if (studyMode === 'quiz') {
        return;
    }
    
    // Nếu người dùng chủ động quay lại thẻ trước trong auto-play mode, reset timer
    if (isAutoPlay && studyMode === 'study') {
        // Clear tất cả timers để reset bộ đếm
        if (flipTimer) {
            clearTimeout(flipTimer);
            flipTimer = null;
        }
        if (autoPlayTimer) {
            clearTimeout(autoPlayTimer);
            autoPlayTimer = null;
        }
    }
    
    if (currentItemIndex > 0) {
        currentItemIndex--;
        // Reset trạng thái lật về false khi quay lại thẻ trước
        isFlipped = false;
        updateStudyCard();
        updateProgress();

        // Nếu đang auto-play, bắt đầu lại chu kỳ từ đầu
        if (isAutoPlay) {
            startAutoPlayCycle();
        }
    }
}

function updateProgress() {
    const currentCardSpan = document.getElementById('currentCard');
    const totalCardsSpan = document.getElementById('totalCards');

    if (currentCardSpan) {
        currentCardSpan.textContent = currentItemIndex + 1;
    }
    if (totalCardsSpan) {
        totalCardsSpan.textContent = items.length;
    }
}

function updateStudyButtons() {
    // Không cần hiển thị buttons nữa vì đã bỏ
}

function setStudyMode(mode) {
    // Dừng auto-play khi chuyển mode
    if (isAutoPlay) {
        stopAutoPlay();
    }
    
    studyMode = mode;
    const studyModeBtn = document.getElementById('studyModeBtn');
    const quizModeBtn = document.getElementById('quizModeBtn');
    const studyCardContainer = document.getElementById('studyCardContainer');
    const quizCardContainer = document.getElementById('quizCardContainer');
    const quizModeBtnHeader = document.getElementById('quizModeBtnHeader');
    const learnBtn = document.querySelector('.learning-mode-btn[data-mode="learn"]');

    const studyOrderToggle = document.getElementById('studyOrderToggle');

    if (mode === 'study') {
        if (studyModeBtn) studyModeBtn.classList.add('active');
        if (quizModeBtn) quizModeBtn.classList.remove('active');
        if (learnBtn) learnBtn.classList.add('active');
        if (quizModeBtnHeader) quizModeBtnHeader.classList.remove('active');
        // Khôi phục thứ tự gốc khi chuyển về study mode
        items = [...originalItems];
        // Reset shuffle state khi chuyển về study mode
        isShuffled = false;
        const shuffleBtn = document.getElementById('shuffleBtn');
        if (shuffleBtn) {
            shuffleBtn.classList.remove('active');
        }
        // Hiển thị study card, ẩn quiz card
        if (studyCardContainer) studyCardContainer.style.display = 'block';
        if (quizCardContainer) quizCardContainer.style.display = 'none';
        // Hiển thị nút chuyển đổi thứ tự học trong study mode
        if (studyOrderToggle) {
            studyOrderToggle.style.display = 'flex';
            studyOrderToggle.style.visibility = 'visible';
        }
    } else {
        if (studyModeBtn) studyModeBtn.classList.remove('active');
        if (quizModeBtn) quizModeBtn.classList.add('active');
        if (learnBtn) learnBtn.classList.remove('active');
        if (quizModeBtnHeader) quizModeBtnHeader.classList.add('active');
        // Trong quiz mode, shuffle thẻ để tăng độ khó
        shuffleItems();
        // Hiển thị quiz card, ẩn study card
        if (studyCardContainer) studyCardContainer.style.display = 'none';
        if (quizCardContainer) quizCardContainer.style.display = 'block';
        // Ẩn nút chuyển đổi thứ tự học trong quiz mode
        if (studyOrderToggle) {
            studyOrderToggle.style.display = 'none';
            studyOrderToggle.style.visibility = 'hidden';
        }
    }

    // Reset state
    currentItemIndex = 0;
    isFlipped = false;
    knownItems = [];
    unknownItems = [];
    quizAnswers = [];
    selectedAnswer = null;
    currentQuizQuestion = null;
    // Reset study order về mặc định khi chuyển mode
    studyOrder = 'front-first';

    if (mode === 'quiz') {
        updateQuizCard();
    } else {
        updateStudyCard();
    }
    updateProgress();
    updateStudyButtons();
}

function shuffleItems() {
    // Shuffle array (Fisher-Yates algorithm)
    const shuffled = [...originalItems];
    for (let i = shuffled.length - 1; i > 0; i--) {
        const j = Math.floor(Math.random() * (i + 1));
        [shuffled[i], shuffled[j]] = [shuffled[j], shuffled[i]];
    }
    items = shuffled;
}

function toggleStudyOrder() {
    const toggleBtn = document.getElementById('studyOrderToggle');

    if (studyOrder === 'front-first') {
        // Chuyển sang back-first
        studyOrder = 'back-first';

        // Cập nhật visual state và tooltip
        if (toggleBtn) {
            toggleBtn.classList.add('active');
            toggleBtn.title = 'Chuyển đổi thứ tự học: Định nghĩa trước';
        }

        // Hiển thị thông báo
        showNotification('Chuyển sang học định nghĩa trước', 'info');
    } else {
        // Chuyển sang front-first
        studyOrder = 'front-first';

        // Cập nhật visual state và tooltip
        if (toggleBtn) {
            toggleBtn.classList.remove('active');
            toggleBtn.title = 'Chuyển đổi thứ tự học: Thuật ngữ trước';
        }

        // Hiển thị thông báo
        showNotification('Chuyển sang học thuật ngữ trước', 'info');
    }

    // Reset flip state và cập nhật card hiện tại
    isFlipped = false;
    updateStudyCard();
}

function toggleShuffle() {
    const shuffleBtn = document.getElementById('shuffleBtn');

    if (isShuffled) {
        // Tắt shuffle - trở về thứ tự ban đầu
        items = [...originalItems];
        isShuffled = false;

        // Cập nhật visual state
        if (shuffleBtn) {
            shuffleBtn.classList.remove('active');
        }

        // Hiển thị thông báo
        showNotification('Đã tắt chế độ xáo trộn', 'info');
    } else {
        // Bật shuffle - xáo trộn ngẫu nhiên
        shuffleItems();
        isShuffled = true;

        // Cập nhật visual state
        if (shuffleBtn) {
            shuffleBtn.classList.add('active');
        }

        // Hiển thị thông báo
        showNotification('Đã bật chế độ xáo trộn', 'success');
    }

    // Reset về thẻ đầu tiên
    currentItemIndex = 0;
    isFlipped = false;

    // Cập nhật UI
    if (studyMode === 'quiz') {
        updateQuizCard();
    } else {
        updateStudyCard();
    }
    updateProgress();
}

function showNotification(message, type = 'info') {
    // Tạo notification element
    const notification = document.createElement('div');
    notification.className = `flashcard-notification flashcard-notification-${type}`;
    notification.textContent = message;
    
    // Thêm vào body
    document.body.appendChild(notification);
    
    // Trigger animation
    setTimeout(() => {
        notification.classList.add('show');
    }, 10);
    
    // Tự động ẩn sau 3 giây
    setTimeout(() => {
        notification.classList.remove('show');
        setTimeout(() => {
            if (notification.parentNode) {
                notification.parentNode.removeChild(notification);
            }
        }, 300);
    }, 3000);
}

function showCompletion() {
    const studyCard = document.getElementById('studyCard');
    const studyContainer = document.querySelector('.study-container');
    
    if (studyCard && studyContainer) {
        const totalCards = items.length;
        const knownCount = knownItems.length;
        const unknownCount = unknownItems.length;
        const completedCount = totalCards;
        const remainingCount = 0;

        // Tạo HTML cho màn hình hoàn thành
        const completionHTML = `
            <div class="completion-screen">
                <div class="completion-header">
                    <h1 class="completion-title">Chúc mừng! Bạn đã ôn tập tất cả các thẻ.</h1>
                    <div class="completion-emoji">🎉</div>
                </div>
                
                <div class="completion-content">
                    <div class="completion-progress">
                        <h3 class="completion-section-title">Tiến độ của bạn</h3>
                        <div class="progress-info">
                            <div class="progress-checkmark">✓</div>
                            <div class="progress-stats">
                                <div class="stat-item stat-completed">
                                    <span class="stat-label">Hoàn thành</span>
                                    <span class="stat-value">${completedCount}</span>
                                </div>
                                <div class="stat-item stat-remaining">
                                    <span class="stat-label">Còn lại</span>
                                    <span class="stat-value">${remainingCount}</span>
                                </div>
                            </div>
                        </div>
                        <button class="btn-back-last" onclick="goToLastCard()">
                            ← Quay lại câu hỏi cuối cùng
                        </button>
                    </div>
                    
                    <div class="completion-next-steps">
                        <h3 class="completion-section-title">Bước tiếp theo</h3>
                        <div class="next-steps-buttons">
                            <button class="btn-next-step btn-practice" onclick="restartStudy()">
                                <span class="step-icon">↻</span>
                                Ôn luyện với các câu hỏi
                            </button>
                            <button class="btn-next-step btn-reset" onclick="resetFlashcard()">
                                Đặt lại Thẻ ghi nhớ
                            </button>
                        </div>
                    </div>
                </div>
            </div>
        `;

        // Thay thế toàn bộ nội dung container
        studyContainer.innerHTML = completionHTML;
    }

    // Hide controls, progress tracker, và learning modes
    const controls = document.querySelector('.study-controls');
    if (controls) {
        controls.style.display = 'none';
    }

    const progressTracker = document.querySelector('.progress-tracker');
    if (progressTracker) {
        progressTracker.style.display = 'none';
    }

    const learningModes = document.querySelector('.learning-modes');
    if (learningModes) {
        learningModes.style.display = 'none';
    }

    const modeSelector = document.querySelector('.study-mode-selector');
    if (modeSelector) {
        modeSelector.style.display = 'none';
    }
}

function goToLastCard() {
    if (items.length > 0) {
        // Khôi phục lại UI study
        const studyContainer = document.querySelector('.study-container');
        if (studyContainer) {
            // Reload trang để quay lại chế độ học
            location.reload();
        }
    }
}

function restartStudy() {
    // Reload trang với query parameter để tự động chuyển sang quiz mode
    const currentUrl = window.location.pathname;
    window.location.href = currentUrl + '?mode=quiz';
}

function resetFlashcard() {
    // Reset về trạng thái ban đầu
    currentItemIndex = 0;
    isFlipped = false;
    knownItems = [];
    unknownItems = [];
    quizAnswers = [];
    
    // Khôi phục thứ tự gốc
    if (originalItems.length > 0) {
        items = [...originalItems];
    }
    
    // Reload để bắt đầu lại
    location.reload();
}

// ==========================
// AUTO-PLAY FUNCTIONS
// ==========================

function toggleAutoPlay() {
    if (isAutoPlay) {
        stopAutoPlay();
    } else {
        startAutoPlay();
    }
}

function startAutoPlay() {
    if (studyMode === 'quiz') {
        // Auto-play chỉ hoạt động trong study mode
        return;
    }
    
    isAutoPlay = true;
    const playBtn = document.getElementById('playBtn');
    if (playBtn) {
        // Đổi icon thành pause
        const svg = playBtn.querySelector('svg');
        if (svg) {
            svg.innerHTML = '<path d="M6 4h4v16H6V4zm8 0h4v16h-4V4z"></path>';
        }
        playBtn.title = 'Tạm dừng';
    }
    
    // Bắt đầu chu kỳ auto-play
    startAutoPlayCycle();
}

function stopAutoPlay() {
    isAutoPlay = false;
    
    // Clear timers
    if (autoPlayTimer) {
        clearTimeout(autoPlayTimer);
        autoPlayTimer = null;
    }
    if (flipTimer) {
        clearTimeout(flipTimer);
        flipTimer = null;
    }
    
    const playBtn = document.getElementById('playBtn');
    if (playBtn) {
        // Đổi icon thành play
        const svg = playBtn.querySelector('svg');
        if (svg) {
            svg.innerHTML = '<polygon points="5 3 19 12 5 21 5 3"></polygon>';
        }
        playBtn.title = 'Phát';
    }
}

function startAutoPlayCycle() {
    if (!isAutoPlay || studyMode === 'quiz') {
        return;
    }
    
    // Clear tất cả timers cũ để tránh conflict
    if (flipTimer) {
        clearTimeout(flipTimer);
        flipTimer = null;
    }
    if (autoPlayTimer) {
        clearTimeout(autoPlayTimer);
        autoPlayTimer = null;
    }
    
    // Đảm bảo thẻ ở trạng thái mặc định dựa trên study order
    const studyCard = document.getElementById('studyCard');
    if (studyOrder === 'front-first') {
        // Trong front-first, đảm bảo hiển thị mặt trước
        if (isFlipped) {
            isFlipped = false;
            if (studyCard) {
                studyCard.classList.remove('flipped');
            }
        }
    } else { // back-first
        // Trong back-first, đảm bảo hiển thị mặt sau
        if (!isFlipped) {
            isFlipped = true;
            if (studyCard) {
                studyCard.classList.add('flipped');
            }
        }
    }
    
    // Sau 5 giây, lật thẻ (chỉ set 1 timer cho việc lật)
    flipTimer = setTimeout(function() {
        if (isAutoPlay && !isFlipped && currentItemIndex < items.length) {
            // Lật thẻ (hàm flipCard sẽ tự động set timer cho next card)
            flipCard();
        }
    }, 5000);
}

// ==========================
// FULLSCREEN FUNCTIONS
// ==========================

function toggleFullscreen() {
    const studyContainer = document.querySelector('.study-container');
    if (!studyContainer) return;
    
    if (!document.fullscreenElement) {
        // Vào fullscreen
        if (studyContainer.requestFullscreen) {
            studyContainer.requestFullscreen();
        } else if (studyContainer.webkitRequestFullscreen) {
            studyContainer.webkitRequestFullscreen();
        } else if (studyContainer.msRequestFullscreen) {
            studyContainer.msRequestFullscreen();
        }
    } else {
        // Thoát fullscreen
        if (document.exitFullscreen) {
            document.exitFullscreen();
        } else if (document.webkitExitFullscreen) {
            document.webkitExitFullscreen();
        } else if (document.msExitFullscreen) {
            document.msExitFullscreen();
        }
    }
}

