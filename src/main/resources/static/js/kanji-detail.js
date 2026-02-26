// Kanji Detail Page JavaScript

document.addEventListener('DOMContentLoaded', function() {
    const character = document.getElementById('kanjiCharacter').textContent.trim();
    
    loadKanjiDetail(character);
});

function loadKanjiDetail(character) {
    console.log('Loading kanji detail for:', character);
    fetch(`/api/kanji/${encodeURIComponent(character)}`)
        .then(response => {
            if (!response.ok) {
                throw new Error(response.status === 404 ? 'not_found' : 'load_failed');
            }
            return response.json();
        })
        .then(data => {
            console.log('Kanji detail data received:', data);
            displayKanjiInfo(data);
            loadVocabulary(character);
        })
        .catch(error => {
            console.error('Error loading kanji detail:', error);
            renderKanjiStrokes([]);
            const statusEl = document.getElementById('strokeStatus');
            if (statusEl) {
                statusEl.textContent = error.message === 'not_found'
                    ? 'Không tìm thấy dữ liệu nét cho ký tự này'
                    : 'Không thể tải dữ liệu kanji';
            }
        });
}

function displayKanjiInfo(data) {
    console.log('Displaying kanji info:', {
        kunyomi: data.kunyomi,
        onyomi: data.onyomi,
        meanings: data.meanings
    });
    
    // Hiển thị readings (nếu có từ API khác)
    const kunyomiList = document.getElementById('kunyomiList');
    if (kunyomiList) {
        if (data.kunyomi && Array.isArray(data.kunyomi) && data.kunyomi.length > 0) {
            kunyomiList.innerHTML = data.kunyomi.map(r => 
                `<span class="reading-badge">${r}</span>`
            ).join('');
        } else {
            kunyomiList.innerHTML = '<span style="color: #64748b;">-</span>';
        }
    }
    
    const onyomiList = document.getElementById('onyomiList');
    if (onyomiList) {
        if (data.onyomi && Array.isArray(data.onyomi) && data.onyomi.length > 0) {
            onyomiList.innerHTML = data.onyomi.map(r => 
                `<span class="reading-badge">${r}</span>`
            ).join('');
        } else {
            onyomiList.innerHTML = '<span style="color: #64748b;">-</span>';
        }
    }
    
    // Hiển thị meanings
    const meaningsEl = document.getElementById('meanings');
    if (meaningsEl) {
        if (data.meanings && Array.isArray(data.meanings) && data.meanings.length > 0) {
            meaningsEl.textContent = data.meanings.join(', ');
        } else {
            meaningsEl.textContent = '-';
        }
    }
    
    // Hiển thị stroke count
    if (data.strokeCount) {
        document.getElementById('strokeCount').textContent = data.strokeCount;
    } else {
        document.getElementById('strokeCount').textContent = '-';
    }
    
    // Hiển thị radical
    if (data.radical) {
        document.getElementById('radical').textContent = data.radical;
    } else {
        document.getElementById('radical').textContent = '-';
    }
    
    // Hiển thị components
    if (data.components && data.components.length > 0) {
        document.getElementById('components').textContent = data.components.join(', ');
    } else {
        document.getElementById('components').textContent = '-';
    }

    renderKanjiStrokes(data.strokes || []);
}


function loadVocabulary(character) {
    fetch(`/api/dictionary/search?q=${encodeURIComponent(character)}`)
        .then(response => response.json())
        .then(data => {
            displayVocabulary(data.words || []);
        })
        .catch(error => {
            console.error('Error loading vocabulary:', error);
            document.getElementById('vocabList').innerHTML = 
                '<div class="loading">Không thể tải từ vựng</div>';
        });
}

function displayVocabulary(words) {
    const vocabList = document.getElementById('vocabList');
    
    if (words.length === 0) {
        vocabList.innerHTML = '<div class="loading">Không có từ vựng</div>';
        return;
    }
    
    // Clear và tạo elements
    vocabList.innerHTML = '';
    
    words.slice(0, 12).forEach(word => {
        const meanings = word.meanings ? word.meanings.slice(0, 2).join(', ') : '';
        const wordText = word.word || '';
        const reading = word.reading || '';
        
        // Tạo element
        const vocabItem = document.createElement('div');
        vocabItem.className = 'vocab-item';
        vocabItem.style.cursor = 'pointer';
        vocabItem.onclick = function() {
            searchVocabulary(wordText);
        };
        
        vocabItem.innerHTML = `
            <div style="font-size: 1.25rem; font-weight: 600; color: white; margin-bottom: 0.5rem;">
                ${escapeHtml(wordText)}
            </div>
            <div style="color: #a5b4fc; margin-bottom: 0.5rem;">
                ${escapeHtml(reading)}
            </div>
            <div style="color: #94a3b8; font-size: 0.875rem;">
                ${escapeHtml(meanings)}
            </div>
        `;
        
        vocabList.appendChild(vocabItem);
    });
}

// Function để escape HTML (tránh XSS)
function escapeHtml(text) {
    if (!text) return '';
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}

// Function để search từ vựng khi click
function searchVocabulary(word) {
    if (!word) return;
    // Chuyển đến trang dictionary search với query parameter
    const encodedWord = encodeURIComponent(word);
    window.location.href = `/dictionary/search?q=${encodedWord}`;
}

function renderKanjiStrokes(strokes) {
    const svg = document.getElementById('kanjiStrokeSvg');
    const statusEl = document.getElementById('strokeStatus');
    if (!svg || !statusEl) {
        return;
    }

    svg.innerHTML = '';

    if (!strokes || strokes.length === 0) {
        statusEl.textContent = 'Chưa có dữ liệu nét';
        return;
    }

    strokes.forEach((pathData, index) => {
        const path = document.createElementNS('http://www.w3.org/2000/svg', 'path');
        path.setAttribute('d', pathData);
        path.classList.add('kanji-stroke-path');
        svg.appendChild(path);

        if (typeof path.getTotalLength === 'function') {
            const length = path.getTotalLength();
            path.style.strokeDasharray = length;
            path.style.strokeDashoffset = length;
            path.style.setProperty('--stroke-length', length);
            path.style.animationDelay = `${index * 0.25}s`;
        }
    });

    statusEl.textContent = `Tổng ${strokes.length} nét`;
}

