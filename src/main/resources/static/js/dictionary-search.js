document.addEventListener('DOMContentLoaded', function() {
    const searchInput = document.getElementById('searchInput');
    const searchBtn = document.getElementById('searchBtn');
    const jlptFilter = document.getElementById('jlptFilter');
    const resultsContainer = document.getElementById('resultsContainer');
    const searchTypeBadge = document.getElementById('searchTypeBadge');
    
    // Kanji Drawing elements
    const drawKanjiBtn = document.getElementById('drawKanjiBtn');
    const kanjiDrawModal = document.getElementById('kanjiDrawModal');
    const closeDrawModal = document.getElementById('closeDrawModal');
    const canvas = document.getElementById('kanjiCanvas');
    const undoBtn = document.getElementById('undoBtn');
    const clearBtn = document.getElementById('clearBtn');
    const recognizeBtn = document.getElementById('recognizeBtn');
    const strokeCountEl = document.getElementById('strokeCount');
    const statusMessage = document.getElementById('statusMessage');
    const suggestionsContainer = document.getElementById('suggestionsContainer');
    
    let searchTimeout;
    let currentQuery = '';
    const DEFAULT_RESULT_LIMIT = 3;
    
    function escapeHtml(text) {
        if (!text) return '';
        const div = document.createElement('div');
        div.textContent = text;
        return div.innerHTML;
    }
    
    const urlParams = new URLSearchParams(window.location.search);
    const queryParam = urlParams.get('q');
    if (queryParam && searchInput) {
        const decodedQuery = decodeURIComponent(queryParam);
        searchInput.value = decodedQuery;
        setTimeout(() => {
            performSearch();
        }, 100);
    }
    
    let isDrawing = false;
    let currentStroke = [];
    let strokes = [];
    let ctx = null;
    
    if (canvas) {
        ctx = canvas.getContext('2d');
        ctx.strokeStyle = '#ff6b35';
        ctx.lineWidth = 5;
        ctx.lineCap = 'round';
        ctx.lineJoin = 'round';
    }

    searchInput.addEventListener('keypress', function(e) {
        if (e.key === 'Enter') {
            performSearch();
        }
    });

    searchBtn.addEventListener('click', performSearch);

    searchInput.addEventListener('input', function() {
        clearTimeout(searchTimeout);
        const query = searchInput.value.trim();
        
        if (query.length >= 2) {
            searchTimeout = setTimeout(() => {
                performSearch();
            }, 500);
        } else {
            clearResults();
        }
    });

    jlptFilter.addEventListener('change', function() {
        if (searchInput.value.trim().length >= 2) {
            performSearch();
        }
    });

    function performSearch() {
        const query = searchInput.value.trim();
        const jlptLevel = jlptFilter.value;
        
        if (!query) {
            clearResults();
            return;
        }

        showLoading();

        // Build URL với JLPT filter nếu có
        let url = `/api/dictionary/search?q=${encodeURIComponent(query)}&limit=${DEFAULT_RESULT_LIMIT}&details=false`;
        if (jlptLevel) {
            url += `&jlpt=${encodeURIComponent(jlptLevel)}`;
        }

        fetch(url)
            .then(response => response.json())
            .then(data => {
                currentQuery = data.query || query;
                displayResults(data);
            })
            .catch(error => {
                console.error('Error:', error);
                showError();
            });
    }

    function displayResults(data) {
        resultsContainer.innerHTML = '';

        // Hiển thị search type badge
        if (data.searchType && data.searchType !== 'unknown' && data.searchType !== 'empty') {
            const typeNames = {
                'kanji': window.i18n?.searchTypeKanji || 'Kanji',
                'hiragana': window.i18n?.searchTypeHiragana || 'Hiragana',
                'katakana': window.i18n?.searchTypeKatakana || 'Katakana',
                'romaji': window.i18n?.searchTypeRomaji || 'Romaji',
                'mixed': window.i18n?.searchTypeMixed || 'Mixed'
            };
            const searchTypeLabel = window.i18n?.searchType || 'Search Type:';
            searchTypeBadge.textContent = `${searchTypeLabel} ${typeNames[data.searchType] || data.searchType}`;
            searchTypeBadge.style.display = 'inline-block';
        } else {
            searchTypeBadge.style.display = 'none';
        }

        if (!data.words || data.words.length === 0) {
            const notFoundMsg = window.i18n?.resultsNotFound || 'No results found for "{0}"';
            const errorMsg = window.i18n?.resultsErrorConnection || 'Connection error or invalid keyword';
            resultsContainer.innerHTML = `
                <div class="no-results">
                    <p>${notFoundMsg.replace('{0}', data.query || '')}</p>
                    ${data.searchType === 'error' ? `<p style="margin-top: 0.5rem; font-size: 0.875rem;">${errorMsg}</p>` : ''}
                </div>
            `;
            return;
        }

        // Hiển thị số kết quả
        const resultsHeader = document.createElement('div');
        resultsHeader.style.cssText = 'margin-bottom: 1rem; color: #94a3b8; font-size: 0.875rem;';
        const foundMsg = window.i18n?.resultsFound || 'Found {0} results';
        resultsHeader.textContent = foundMsg.replace('{0}', data.totalResults || 0);
        resultsContainer.appendChild(resultsHeader);

        data.words.forEach(word => {
            const wordCard = createWordCard(word);
            resultsContainer.appendChild(wordCard);
        });
    }

    function createWordCard(word) {
        const card = document.createElement('div');
        card.className = 'word-card';
        card.dataset.word = word.word || '';
        card.dataset.reading = word.reading || '';
        card.dataset.detailsLoaded = 'false';

        let wordDisplay = word.word || '';
        if (wordDisplay) {
            const kanjiRegex = /[\u4E00-\u9FAF]/g;
            wordDisplay = wordDisplay.replace(kanjiRegex, (match) => {
                return `<span class="kanji-link" onclick="window.location.href='/kanji/detail/${match}'">${match}</span>`;
            });
        }

        const readingsHtml = word.reading 
            ? `<div class="word-reading">${word.reading}</div>`
            : '';

        const noMeaningMsg = window.i18n?.wordNoMeaning || 'No meaning available';
        const englishMeanings = word.meanings && word.meanings.length > 0
            ? word.meanings.slice(0, 3)
            : [];

        const meaningsHtml = englishMeanings.length > 0
            ? `<ul class="word-meanings">${englishMeanings.map(m => `<li>${escapeHtml(m)}</li>`).join('')}</ul>`
            : `<p style="color: #64748b;">${noMeaningMsg}</p>`;

        const tags = [];
        if (word.partsOfSpeech && word.partsOfSpeech.length > 0) {
            tags.push(...word.partsOfSpeech.map(t => `<span class="word-tag">${t}</span>`));
        }
        if (word.jlpt && word.jlpt.length > 0) {
            tags.push(...word.jlpt.map(j => `<span class="word-tag">${j.toUpperCase()}</span>`));
        }
        if (word.isCommon) {
            const commonLabel = window.i18n?.wordCommon || 'Common';
            tags.push(`<span class="word-tag common-badge">${commonLabel}</span>`);
        }
        if (word.tags && word.tags.length > 0) {
            tags.push(...word.tags.map(t => `<span class="word-tag">${t}</span>`));
        }

        const tagsHtml = tags.length > 0
            ? `<div class="word-tags">${tags.join('')}</div>`
            : '';

        const showDetailsLabel = window.i18n?.wordShowDetails || 'Show Details';
        const hideDetailsLabel = window.i18n?.wordHideDetails || 'Hide Details';

        card.innerHTML = `
            <div class="word-header">
                <div class="word-japanese">${wordDisplay}</div>
                ${readingsHtml}
            </div>
            ${meaningsHtml}
            ${tagsHtml}
            <button class="word-toggle-btn" type="button">${showDetailsLabel}</button>
            <div class="word-details" style="display: none;">
                <div class="details-body"></div>
            </div>
        `;

        const toggleBtn = card.querySelector('.word-toggle-btn');
        const detailsSection = card.querySelector('.word-details');
        const detailsBody = detailsSection.querySelector('.details-body');

        toggleBtn.addEventListener('click', async () => {
            const isVisible = detailsSection.style.display === 'block';
            if (isVisible) {
                detailsSection.style.display = 'none';
                toggleBtn.textContent = showDetailsLabel;
                toggleBtn.classList.remove('active');
                return;
            }

            detailsSection.style.display = 'block';
            toggleBtn.textContent = hideDetailsLabel;
             toggleBtn.classList.add('active');

            if (card.dataset.detailsLoaded === 'true') {
                return;
            }

            const loadingDetailsMsg = window.i18n?.wordLoadingDetails || 'Loading details...';
            const loadErrorMsg = window.i18n?.wordLoadDetailsError || 'Unable to load details.';
            detailsBody.innerHTML = `<div class="loading">${loadingDetailsMsg}</div>`;
            try {
                const detail = await fetchWordDetail(card.dataset.word, card.dataset.reading);
                if (!detail) {
                    detailsBody.innerHTML = `<p style="color:#f87171;">${loadErrorMsg}</p>`;
                    return;
                }
                renderWordDetails(detail, detailsBody);
                card.dataset.detailsLoaded = 'true';
            } catch (error) {
                console.error('Load detail error:', error);
                detailsBody.innerHTML = `<p style="color:#f87171;">${loadErrorMsg}</p>`;
            }
        });

        return card;
    }

    async function fetchWordDetail(word, reading) {
        if (!currentQuery) {
            currentQuery = searchInput.value.trim();
        }
        let url = `/api/dictionary/word-detail?q=${encodeURIComponent(currentQuery)}`;
        if (word) {
            url += `&word=${encodeURIComponent(word)}`;
        }
        if (reading) {
            url += `&reading=${encodeURIComponent(reading)}`;
        }
        const response = await fetch(url);
        if (!response.ok) {
            throw new Error(`Detail request failed: ${response.status}`);
        }
        return response.json();
    }

    function renderWordDetails(detail, container) {
        if (!detail || !container) return;

        const hasVietnamese = detail.vietnameseMeanings && detail.vietnameseMeanings.length > 0;
        
        let meaningsHtml = '';
        let meaningsLabel = '';
        
        if (hasVietnamese) {
            meaningsHtml = `<ul class="word-meanings">${detail.vietnameseMeanings.map(m => `<li>${escapeHtml(m)}</li>`).join('')}</ul>`;
            const vietnameseLabel = window.i18n?.wordVietnamese || 'Vietnamese:';
            meaningsLabel = `<div class="meanings-label">${vietnameseLabel}</div>`;
        } else {
            const noVietnameseMsg = window.i18n?.wordNoVietnameseTranslation || 'No Vietnamese translation available';
            meaningsHtml = `<p style="color:#64748b;">${noVietnameseMsg}</p>`;
        }

        const tags = [];
        if (detail.partsOfSpeech) {
            tags.push(...detail.partsOfSpeech.map(t => `<span class="word-tag">${t}</span>`));
        }
        if (detail.jlpt) {
            tags.push(...detail.jlpt.map(j => `<span class="word-tag">${j}</span>`));
        }
        if (detail.isCommon) {
            tags.push(`<span class="word-tag common-badge">${window.i18n?.wordCommon || 'Common'}</span>`);
        }
        if (detail.tags) {
            tags.push(...detail.tags.map(t => `<span class="word-tag">${t}</span>`));
        }

        const tagsHtml = tags.length > 0 ? `<div class="word-tags">${tags.join('')}</div>` : '';

        let kanjiInfoHtml = '';
        if (detail.kanjiInfo && detail.kanjiInfo.length > 0) {
            const onyomiLabel = window.i18n?.kanjiInfoOnyomi || 'On:';
            const kunyomiLabel = window.i18n?.kanjiInfoKunyomi || 'Kun:';
            const meaningLabel = window.i18n?.kanjiInfoMeaning || 'Meaning:';
            const kanjiInfoTitle = window.i18n?.kanjiInfoTitle || 'Kanji Information:';
            
            const kanjiInfoItems = detail.kanjiInfo.map(kanji => {
                let kanjiDetails = `<div class="kanji-info-item">`;
                kanjiDetails += `<div class="kanji-char-large">${kanji.character || ''}</div>`;
                kanjiDetails += `<div class="kanji-details">`;
                if (kanji.onyomi && kanji.onyomi.length > 0) {
                    kanjiDetails += `<div class="kanji-reading"><span class="reading-label">${onyomiLabel}</span> <span class="reading-values">${kanji.onyomi.join('、')}</span></div>`;
                }
                if (kanji.kunyomi && kanji.kunyomi.length > 0) {
                    kanjiDetails += `<div class="kanji-reading"><span class="reading-label">${kunyomiLabel}</span> <span class="reading-values">${kanji.kunyomi.join('、')}</span></div>`;
                }
                if (kanji.meanings && kanji.meanings.length > 0) {
                    kanjiDetails += `<div class="kanji-meaning"><span class="meaning-label">${meaningLabel}</span> <span class="meaning-values">${kanji.meanings.join(', ')}</span></div>`;
                }
                kanjiDetails += `</div></div>`;
                return kanjiDetails;
            }).join('');

            kanjiInfoHtml = `
                <div class="kanji-info-section">
                    <div class="kanji-info-title">${kanjiInfoTitle}</div>
                    <div class="kanji-info-grid">${kanjiInfoItems}</div>
                </div>
            `;
        }

        container.innerHTML = `
            ${meaningsLabel}
            ${meaningsHtml}
            ${tagsHtml}
            ${kanjiInfoHtml}
        `;
    }

    function showLoading() {
        const loadingMsg = window.i18n?.resultsLoading || 'Searching...';
        resultsContainer.innerHTML = `
            <div class="loading">
                <p>${loadingMsg}</p>
            </div>
        `;
    }

    function showError(message) {
        const errorMsg = message || (window.i18n?.resultsError || 'Error occurred while searching');
        resultsContainer.innerHTML = `
            <div class="no-results">
                <p>${errorMsg}</p>
            </div>
        `;
    }

    function clearResults() {
        const emptyMsg = window.i18n?.resultsEmpty || 'Enter keyword to start searching';
        resultsContainer.innerHTML = `
            <div class="no-results">
                <p>${emptyMsg}</p>
            </div>
        `;
        searchTypeBadge.style.display = 'none';
    }
    
    // ==================== Kanji Drawing Functions ====================
    
    // Check premium status from server (passed via Thymeleaf)
    const isPremium = window.isPremium === true;
    const showUpgrade = window.showUpgrade === true;
    
    // Open/Close Modal
    if (drawKanjiBtn) {
        drawKanjiBtn.addEventListener('click', () => {
            // ✅ Kiểm tra premium trước khi mở modal
            if (!isPremium || showUpgrade) {
                // Hiển thị popup yêu cầu upgrade
                if (window.PremiumPopup && window.PremiumPopup.show) {
                    window.PremiumPopup.show();
                }
                return;
            }
            
            if (kanjiDrawModal) {
                kanjiDrawModal.style.display = 'flex';
                resetCanvas();
            }
        });
    }
    
    if (closeDrawModal) {
        closeDrawModal.addEventListener('click', () => {
            if (kanjiDrawModal) {
                kanjiDrawModal.style.display = 'none';
            }
        });
    }
    
    // Close modal when clicking outside
    if (kanjiDrawModal) {
        kanjiDrawModal.addEventListener('click', (e) => {
            if (e.target === kanjiDrawModal) {
                kanjiDrawModal.style.display = 'none';
            }
        });
    }
    
    // Canvas Drawing Functions
    function resetCanvas() {
        if (!ctx || !canvas) return;
        ctx.clearRect(0, 0, canvas.width, canvas.height);
        strokes = [];
        currentStroke = [];
        updateStrokeCount();
        clearStatus();
        clearSuggestions();
    }
    
    function startDrawing(e) {
        if (!ctx) return;
        isDrawing = true;
        const point = getPoint(e);
        currentStroke = [point];
        ctx.beginPath();
        ctx.moveTo(point.x, point.y);
    }
    
    function draw(e) {
        if (!ctx || !isDrawing) return;
        const point = getPoint(e);
        currentStroke.push(point);
        ctx.lineTo(point.x, point.y);
        ctx.stroke();
    }
    
    function stopDrawing() {
        if (!isDrawing) return;
        isDrawing = false;
        if (currentStroke.length > 0) {
            strokes.push({
                points: [...currentStroke]
            });
            updateStrokeCount();
        }
        currentStroke = [];
    }
    
    function getPoint(e) {
        if (!canvas) return { x: 0, y: 0, t: Date.now() };
        const rect = canvas.getBoundingClientRect();
        const scaleX = canvas.width / rect.width;
        const scaleY = canvas.height / rect.height;
        
        let x, y;
        if (e.touches && e.touches.length > 0) {
            x = (e.touches[0].clientX - rect.left) * scaleX;
            y = (e.touches[0].clientY - rect.top) * scaleY;
        } else {
            x = (e.clientX - rect.left) * scaleX;
            y = (e.clientY - rect.top) * scaleY;
        }
        
        return {
            x: Math.max(0, Math.min(x, canvas.width)),
            y: Math.max(0, Math.min(y, canvas.height)),
            t: Date.now()
        };
    }
    
    function updateStrokeCount() {
        if (strokeCountEl) {
            const strokeCountMsg = window.i18n?.kanjiDrawStrokeCount || 'Strokes drawn: {0}';
            strokeCountEl.textContent = strokeCountMsg.replace('{0}', strokes.length);
        }
    }
    
    function clearStatus() {
        if (statusMessage) {
            statusMessage.textContent = '';
            statusMessage.className = 'status-message';
        }
    }
    
    function showStatus(message, type = 'info') {
        if (statusMessage) {
            statusMessage.textContent = message;
            statusMessage.className = `status-message ${type}`;
        }
    }
    
    function clearSuggestions() {
        if (suggestionsContainer) {
            const placeholderMsg = window.i18n?.kanjiDrawPlaceholder || 'Draw a character then click "Find Kanji"';
            suggestionsContainer.innerHTML = `<p class="placeholder-text">${placeholderMsg}</p>`;
        }
    }
    
    function undoLastStroke() {
        if (!ctx || strokes.length === 0) return;
        strokes.pop();
        redrawCanvas();
        updateStrokeCount();
        clearSuggestions();
    }
    
    function redrawCanvas() {
        if (!ctx || !canvas) return;
        ctx.clearRect(0, 0, canvas.width, canvas.height);
        strokes.forEach(stroke => {
            if (stroke.points.length < 2) return;
            ctx.beginPath();
            ctx.moveTo(stroke.points[0].x, stroke.points[0].y);
            for (let i = 1; i < stroke.points.length; i++) {
                ctx.lineTo(stroke.points[i].x, stroke.points[i].y);
            }
            ctx.stroke();
        });
    }
    
    async function recognizeKanji() {
        const drawFirstMsg = window.i18n?.kanjiDrawDrawFirst || 'Please draw at least one stroke before searching.';
        const sendingMsg = window.i18n?.kanjiDrawSending || 'Sending data...';
        const noMatchMsg = window.i18n?.kanjiDrawNoMatch || 'No matching kanji found. Try drawing again with clearer strokes.';
        const recognitionErrorMsg = window.i18n?.kanjiDrawRecognitionError || 'Unable to recognize, please try again later.';
        
        if (!strokes || strokes.length === 0) {
            showStatus(drawFirstMsg, 'error');
            return;
        }
        
        if (!canvas) return;
        
        showStatus(sendingMsg, 'info');
        if (recognizeBtn) recognizeBtn.disabled = true;
        
        try {
            const requestData = {
                width: canvas.width,
                height: canvas.height,
                strokes: strokes,
                fuzzy: true,
                offby1: false,
                maxResults: 20
            };
            
            const response = await fetch('/api/handwriting/recognize', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json'
                },
                body: JSON.stringify(requestData)
            });
            
            const data = await response.json();
            
            // ✅ Kiểm tra lỗi premium từ API
            if (data.error) {
                // Sử dụng i18n message nếu có, fallback về error từ API
                let errorMsg = data.error;
                if (response.status === 403) {
                    errorMsg = window.i18n?.premiumErrorRequired || data.error;
                } else if (response.status === 401) {
                    errorMsg = window.i18n?.premiumErrorLoginRequired || data.error;
                }
                showStatus(errorMsg, 'error');
                // Nếu là lỗi premium, đóng modal và redirect sau 2 giây
                if (response.status === 403 || response.status === 401) {
                    setTimeout(() => {
                        if (kanjiDrawModal) {
                            kanjiDrawModal.style.display = 'none';
                        }
                        window.location.href = '/premium';
                    }, 2000);
                }
                return;
            }
            
            if (!response.ok) {
                throw new Error(`HTTP error! status: ${response.status}`);
            }
            
            if (data.candidates && data.candidates.length > 0) {
                displaySuggestions(data.candidates);
                const successMsg = window.i18n?.kanjiDrawSuccess || `Received ${data.candidates.length} suggestions`;
                showStatus(successMsg.replace('{0}', data.candidates.length), 'success');
            } else {
                clearSuggestions();
                showStatus(noMatchMsg, 'error');
            }
        } catch (error) {
            console.error('Recognition error:', error);
            showStatus(recognitionErrorMsg, 'error');
            clearSuggestions();
        } finally {
            if (recognizeBtn) recognizeBtn.disabled = false;
        }
    }
    
    function displaySuggestions(candidates) {
        if (!suggestionsContainer || candidates.length === 0) {
            clearSuggestions();
            return;
        }
        
        const grid = document.createElement('div');
        grid.className = 'kanji-grid';
        
        candidates.forEach(candidate => {
            const card = document.createElement('div');
            card.className = 'kanji-card';
            card.onclick = () => {
                // Điền Kanji vào search input và tự động search
                if (searchInput) {
                    searchInput.value = candidate.character;
                    if (kanjiDrawModal) {
                        kanjiDrawModal.style.display = 'none';
                    }
                    // Tự động search
                    performSearch();
                }
            };
            
            card.innerHTML = `
                <div class="kanji-char">${candidate.character}</div>
                <div class="kanji-info">
                    <div>Nét: ${candidate.strokeCount || strokes.length}</div>
                    <div>Độ khớp: <span class="score-badge">${candidate.score.toFixed(0)}%</span></div>
                </div>
            `;
            
            grid.appendChild(card);
        });
        
        suggestionsContainer.innerHTML = '';
        suggestionsContainer.appendChild(grid);
    }
    
    // Canvas Event Listeners
    if (canvas) {
        canvas.addEventListener('mousedown', startDrawing);
        canvas.addEventListener('mousemove', draw);
        canvas.addEventListener('mouseup', stopDrawing);
        canvas.addEventListener('mouseleave', stopDrawing);
        
        // Touch events for mobile
        canvas.addEventListener('touchstart', (e) => {
            e.preventDefault();
            startDrawing(e);
        });
        canvas.addEventListener('touchmove', (e) => {
            e.preventDefault();
            draw(e);
        });
        canvas.addEventListener('touchend', (e) => {
            e.preventDefault();
            stopDrawing();
        });
    }
    
    // Control buttons
    if (undoBtn) {
        undoBtn.addEventListener('click', undoLastStroke);
    }
    if (clearBtn) {
        clearBtn.addEventListener('click', resetCanvas);
    }
    if (recognizeBtn) {
        recognizeBtn.addEventListener('click', recognizeKanji);
    }
    
    // Initialize
    if (strokeCountEl) {
        updateStrokeCount();
    }
});

