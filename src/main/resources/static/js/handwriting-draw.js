// Handwriting Recognition Canvas
(function() {
    'use strict';

    const canvas = document.getElementById('kanjiCanvas');
    const ctx = canvas.getContext('2d');
    const undoBtn = document.getElementById('undoBtn');
    const clearBtn = document.getElementById('clearBtn');
    const recognizeBtn = document.getElementById('recognizeBtn');
    const strokeCountEl = document.getElementById('strokeCount');
    const statusMessage = document.getElementById('statusMessage');
    const suggestionsContainer = document.getElementById('suggestionsContainer');

    let isDrawing = false;
    let currentStroke = [];
    let strokes = [];
    let currentPath = [];

    // Canvas setup
    ctx.strokeStyle = '#ff6b35';
    ctx.lineWidth = 5;
    ctx.lineCap = 'round';
    ctx.lineJoin = 'round';

    // Drawing functions
    function startDrawing(e) {
        isDrawing = true;
        const point = getPoint(e);
        currentStroke = [point];
        currentPath = [point];
        ctx.beginPath();
        ctx.moveTo(point.x, point.y);
    }

    function draw(e) {
        if (!isDrawing) return;
        const point = getPoint(e);
        currentPath.push(point);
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
        currentPath = [];
    }

    function getPoint(e) {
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
        strokeCountEl.textContent = `Số nét đã vẽ: ${strokes.length}`;
    }

    function clearCanvas() {
        ctx.clearRect(0, 0, canvas.width, canvas.height);
        strokes = [];
        currentStroke = [];
        currentPath = [];
        updateStrokeCount();
        clearStatus();
        clearSuggestions();
    }

    function undoLastStroke() {
        if (strokes.length === 0) return;
        strokes.pop();
        redrawCanvas();
        updateStrokeCount();
        clearSuggestions();
    }

    function redrawCanvas() {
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

    function clearStatus() {
        statusMessage.textContent = '';
        statusMessage.className = 'status-message';
    }

    function showStatus(message, type = 'info') {
        statusMessage.textContent = message;
        statusMessage.className = `status-message ${type}`;
    }

    function clearSuggestions() {
        suggestionsContainer.innerHTML = '<p class="placeholder-text">Vẽ ký tự ở ô bên trái rồi bấm "Tìm Kanji" để nhận gợi ý.</p>';
    }

    async function recognizeKanji() {
        if (strokes.length === 0) {
            showStatus('Vui lòng vẽ ít nhất một nét trước khi tìm kiếm.', 'error');
            return;
        }

        showStatus('Đang gửi dữ liệu...', 'info');
        recognizeBtn.disabled = true;

        try {
            const requestData = {
                width: canvas.width,
                height: canvas.height,
                strokes: strokes,
                fuzzy: true,
                offby1: true,
                maxResults: 20
            };

            const response = await fetch('/api/handwriting/recognize', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json'
                },
                body: JSON.stringify(requestData)
            });

            if (!response.ok) {
                throw new Error(`HTTP error! status: ${response.status}`);
            }

            const data = await response.json();
            
            if (data.candidates && data.candidates.length > 0) {
                displaySuggestions(data.candidates);
                showStatus(`Đã nhận ${data.candidates.length} gợi ý`, 'success');
            } else {
                clearSuggestions();
                showStatus('Không tìm thấy kanji phù hợp. Thử vẽ lại với nét rõ ràng hơn.', 'error');
            }
        } catch (error) {
            console.error('Recognition error:', error);
            showStatus('Không thể nhận dạng, thử lại sau', 'error');
            clearSuggestions();
        } finally {
            recognizeBtn.disabled = false;
        }
    }

    function displaySuggestions(candidates) {
        if (candidates.length === 0) {
            clearSuggestions();
            return;
        }

        const grid = document.createElement('div');
        grid.className = 'kanji-grid';

        candidates.forEach(candidate => {
            const card = document.createElement('div');
            card.className = 'kanji-card';
            card.onclick = () => {
                // Copy to clipboard
                navigator.clipboard.writeText(candidate.character).then(() => {
                    showStatus(`Đã copy "${candidate.character}" vào clipboard`, 'success');
                });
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

    // Event listeners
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

    undoBtn.addEventListener('click', undoLastStroke);
    clearBtn.addEventListener('click', clearCanvas);
    recognizeBtn.addEventListener('click', recognizeKanji);

    // Initialize
    updateStrokeCount();
})();

