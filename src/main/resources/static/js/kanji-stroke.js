// Kanji Stroke Order Display
let currentKanji = null;
let strokePaths = [];

// Show kanji modal
function showKanjiModal(character, onyomi, kunyomi, meaning) {
    const modal = document.getElementById('kanji-modal');
    const modalChar = document.getElementById('modal-kanji-char');
    const modalOnyomi = document.getElementById('modal-kanji-onyomi');
    const modalKunyomi = document.getElementById('modal-kanji-kunyomi');
    const modalMeaning = document.getElementById('modal-kanji-meaning');
    
    // Set kanji info
    modalChar.textContent = character;
    modalOnyomi.textContent = onyomi ? '音読み: ' + onyomi : '';
    modalKunyomi.textContent = kunyomi ? '訓読み: ' + kunyomi : '';
    modalMeaning.textContent = meaning;
    
    // Show modal
    modal.style.display = 'block';
    
    // Load stroke order
    currentKanji = character;
    loadKanjiStrokeOrder(character);
}

// Close kanji modal
function closeKanjiModal() {
    const modal = document.getElementById('kanji-modal');
    modal.style.display = 'none';
    currentKanji = null;
    strokePaths = [];
}

// Load kanji stroke order from API
async function loadKanjiStrokeOrder(character) {
    const svgContainer = document.getElementById('kanji-stroke-svg');
    const totalStrokesSpan = document.getElementById('total-strokes');
    
    // Clear previous content
    svgContainer.innerHTML = '';
    totalStrokesSpan.textContent = '0';
    strokePaths = [];
    
    // Show loading
    svgContainer.innerHTML = '<div style="color: #cbd5e1;">Loading stroke order...</div>';
    
    try {
        // Get Unicode code point - handle surrogate pairs correctly
        let codePoint;
        if (character.length === 1) {
            codePoint = character.codePointAt(0);
        } else {
            // Handle multi-character or surrogate pairs
            codePoint = character.codePointAt(0);
            if (codePoint >= 0xD800 && codePoint <= 0xDBFF) {
                // High surrogate
                const low = character.codePointAt(1);
                codePoint = (codePoint - 0xD800) * 0x400 + (low - 0xDC00) + 0x10000;
            }
        }
        
        const codePointHex = codePoint.toString(16).toUpperCase().padStart(5, '0');
        
        // Try multiple sources for stroke order data
        // KanjiVG uses different naming conventions - try both 4-digit and 5-digit codes
        const codePointHex4 = codePoint.toString(16).toUpperCase().padStart(4, '0');
        const sources = [
            `https://raw.githubusercontent.com/KanjiVG/kanjivg/master/kanji/${codePointHex}.svg`,
            `https://raw.githubusercontent.com/KanjiVG/kanjivg/master/kanji/${codePointHex4}.svg`,
            `https://cdn.jsdelivr.net/gh/KanjiVG/kanjivg@master/kanji/${codePointHex}.svg`,
            `https://cdn.jsdelivr.net/gh/KanjiVG/kanjivg@master/kanji/${codePointHex4}.svg`,
            `https://kanjiapi.dev/v1/kanji/${encodeURIComponent(character)}`
        ];
        
        let svgText = null;
        let svgResponse = null;
        
        // Try each source
        let useKanjiApi = false;
        for (const url of sources) {
            try {
                svgResponse = await fetch(url, { 
                    method: 'GET',
                    headers: {
                        'Accept': url.includes('kanjiapi.dev') ? 'application/json' : 'image/svg+xml'
                    }
                });
                
                if (svgResponse.ok) {
                    if (url.includes('kanjiapi.dev')) {
                        // KanjiAPI returns JSON, need to extract stroke data differently
                        try {
                            const jsonData = await svgResponse.json();
                            useKanjiApi = true;
                            // Try to get stroke order from kanjiapi data
                            // KanjiAPI may have different structures - check multiple possibilities
                            if (jsonData.strokes && (Array.isArray(jsonData.strokes) || typeof jsonData.strokes === 'object')) {
                                // Create SVG from stroke data
                                svgText = createSVGFromKanjiAPI(jsonData, character);
                                if (svgText) break;
                            }
                        } catch (jsonError) {
                            console.log('Error parsing KanjiAPI JSON:', jsonError);
                            continue;
                        }
                    } else {
                        svgText = await svgResponse.text();
                        // Check if it's valid SVG
                        if (svgText && svgText.includes('<svg') && svgText.includes('</svg>')) {
                            break;
                        }
                    }
                }
            } catch (e) {
                console.log(`Failed to load from ${url}:`, e);
                continue;
            }
        }
        
        if (!svgText || (!useKanjiApi && (!svgResponse || !svgResponse.ok))) {
            // Fallback: create simple representation
            createSimpleKanjiDisplay(character, svgContainer, 0);
            return;
        }
        
        // Parse SVG
        let svgElement;
        if (useKanjiApi) {
            // SVG already created from KanjiAPI JSON data
            const parser = new DOMParser();
            const svgDoc = parser.parseFromString(svgText, 'image/svg+xml');
            svgElement = svgDoc.querySelector('svg');
            
            if (svgElement) {
                svgContainer.innerHTML = '';
                svgContainer.appendChild(svgElement);
                
                // Count strokes from the SVG
                const paths = svgElement.querySelectorAll('path');
                totalStrokesSpan.textContent = paths.length;
                return; // Done with KanjiAPI
            }
        } else {
            // Parse SVG from KanjiVG
            const parser = new DOMParser();
            const svgDoc = parser.parseFromString(svgText, 'image/svg+xml');
            
            // Check for parsing errors
            const parserError = svgDoc.querySelector('parsererror');
            if (parserError) {
                console.error('SVG parsing error:', parserError.textContent);
                createSimpleKanjiDisplay(character, svgContainer, 0);
                return;
            }
            
            svgElement = svgDoc.querySelector('svg');
        }
        
        if (!svgElement) {
            createSimpleKanjiDisplay(character, svgContainer, 0);
            return;
        }
        
        // Extract stroke paths - look for paths with kvg:strokeOrder attribute or just all paths
        let paths = svgElement.querySelectorAll('path[kvg\\:strokeOrder]');
        if (paths.length === 0) {
            // Try without namespace
            paths = svgElement.querySelectorAll('path[strokeOrder]');
        }
        if (paths.length === 0) {
            // Fallback: get all paths and sort by stroke order if available
            paths = svgElement.querySelectorAll('path');
        }
        
        strokePaths = Array.from(paths);
        
        // Sort paths by stroke order if available
        strokePaths.sort((a, b) => {
            const orderA = parseInt(a.getAttribute('kvg:strokeOrder') || a.getAttribute('strokeOrder') || '999');
            const orderB = parseInt(b.getAttribute('kvg:strokeOrder') || b.getAttribute('strokeOrder') || '999');
            return orderA - orderB;
        });
        
        if (strokePaths.length === 0) {
            createSimpleKanjiDisplay(character, svgContainer, 0);
            return;
        }
        
        // Get viewBox
        const viewBox = svgElement.getAttribute('viewBox') || '0 0 109 109';
        
        // Create new SVG with proper styling
        const newSvg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
        newSvg.setAttribute('viewBox', viewBox);
        newSvg.setAttribute('width', '100%');
        newSvg.setAttribute('height', '100%');
        newSvg.setAttribute('xmlns', 'http://www.w3.org/2000/svg');
        
        // Add paths with stroke order numbers
        strokePaths.forEach((path, index) => {
            const strokeNumber = index + 1;
            
            // Add path
            const newPath = document.createElementNS('http://www.w3.org/2000/svg', 'path');
            const pathData = path.getAttribute('d');
            if (!pathData) return; // Skip paths without data
            
            newPath.setAttribute('d', pathData);
            newPath.setAttribute('data-stroke', strokeNumber);
            newSvg.appendChild(newPath);
            
            // Get path start point for number placement
            const startPoint = getPathStartPoint(pathData);
            
            // Add stroke number text with background circle for visibility
            if (startPoint) {
                // Add background circle for better visibility
                const circle = document.createElementNS('http://www.w3.org/2000/svg', 'circle');
                circle.setAttribute('cx', startPoint.x);
                circle.setAttribute('cy', startPoint.y);
                circle.setAttribute('r', '8');
                circle.setAttribute('fill', 'rgba(0, 0, 0, 0.7)');
                circle.setAttribute('stroke', '#22c55e');
                circle.setAttribute('stroke-width', '1.5');
                newSvg.appendChild(circle);
                
                // Add stroke number text
                const text = document.createElementNS('http://www.w3.org/2000/svg', 'text');
                text.setAttribute('x', startPoint.x);
                text.setAttribute('y', startPoint.y);
                text.setAttribute('class', 'stroke-number');
                text.setAttribute('text-anchor', 'middle');
                text.setAttribute('dominant-baseline', 'middle');
                text.setAttribute('font-size', '12');
                text.setAttribute('font-weight', 'bold');
                text.setAttribute('fill', '#22c55e');
                text.setAttribute('stroke', '#ffffff');
                text.setAttribute('stroke-width', '1');
                text.setAttribute('paint-order', 'stroke fill');
                text.textContent = strokeNumber;
                newSvg.appendChild(text);
            }
        });
        
        svgContainer.innerHTML = '';
        svgContainer.appendChild(newSvg);
        
        // Update stroke counter
        totalStrokesSpan.textContent = strokePaths.length;
        
    } catch (error) {
        console.error('Error loading kanji stroke order:', error);
        // Fallback: create simple display
        createSimpleKanjiDisplay(character, svgContainer, 0);
    }
}

// Get start point of SVG path for number placement
function getPathStartPoint(pathData) {
    if (!pathData) return null;
    
    // Parse path data to find first move or line command
    const commands = pathData.match(/[MmLlHhVvCcSsQqTtAaZz][^MmLlHhVvCcSsQqTtAaZz]*/g);
    if (!commands || commands.length === 0) return null;
    
    let currentX = 0;
    let currentY = 0;
    let startX = null;
    let startY = null;
    
    // Process commands to track position and find start point
    for (let i = 0; i < commands.length; i++) {
        const command = commands[i];
        const commandType = command[0];
        const coords = command.substring(1).trim().split(/[\s,]+/).filter(c => c && !isNaN(parseFloat(c))).map(Number);
        
        if (commandType === 'M' || commandType === 'm') {
            // Move command - this is usually the start
            if (coords.length >= 2) {
                if (commandType === 'M') {
                    startX = coords[0];
                    startY = coords[1];
                    currentX = coords[0];
                    currentY = coords[1];
                } else {
                    startX = currentX + coords[0];
                    startY = currentY + coords[1];
                    currentX = startX;
                    currentY = startY;
                }
                break; // Found start point
            }
        } else if (commandType === 'L' || commandType === 'l') {
            // Line command - if no M command before, use this as start
            if (coords.length >= 2 && startX === null) {
                if (commandType === 'L') {
                    startX = coords[0];
                    startY = coords[1];
                } else {
                    startX = currentX + coords[0];
                    startY = currentY + coords[1];
                }
                break;
            }
            if (coords.length >= 2) {
                if (commandType === 'L') {
                    currentX = coords[0];
                    currentY = coords[1];
                } else {
                    currentX += coords[0];
                    currentY += coords[1];
                }
            }
        } else if (commandType === 'H' || commandType === 'h') {
            // Horizontal line
            if (coords.length >= 1 && startX === null) {
                startX = commandType === 'H' ? coords[0] : currentX;
                startY = currentY || 54.5;
                break;
            }
            if (coords.length >= 1) {
                currentX = commandType === 'H' ? coords[0] : (currentX + coords[0]);
            }
        } else if (commandType === 'V' || commandType === 'v') {
            // Vertical line
            if (coords.length >= 1 && startX === null) {
                startX = currentX || 54.5;
                startY = commandType === 'V' ? coords[0] : currentY;
                break;
            }
            if (coords.length >= 1) {
                currentY = commandType === 'V' ? coords[0] : (currentY + coords[0]);
            }
        } else if (commandType === 'C' || commandType === 'c') {
            // Cubic Bezier curve
            if (coords.length >= 2 && startX === null) {
                startX = commandType === 'C' ? coords[0] : currentX;
                startY = commandType === 'C' ? coords[1] : currentY;
                break;
            }
            if (coords.length >= 6) {
                currentX = commandType === 'C' ? coords[4] : (currentX + coords[4]);
                currentY = commandType === 'C' ? coords[5] : (currentY + coords[5]);
            }
        } else if (commandType === 'Q' || commandType === 'q') {
            // Quadratic Bezier curve
            if (coords.length >= 2 && startX === null) {
                startX = commandType === 'Q' ? coords[0] : currentX;
                startY = commandType === 'Q' ? coords[1] : currentY;
                break;
            }
            if (coords.length >= 4) {
                currentX = commandType === 'Q' ? coords[2] : (currentX + coords[2]);
                currentY = commandType === 'Q' ? coords[3] : (currentY + coords[3]);
            }
        }
    }
    
    // Return found start point or try to extract from first command
    if (startX !== null && startY !== null) {
        return { x: startX, y: startY };
    }
    
    // Fallback: try to extract first two numbers from first command
    const firstCommand = commands[0];
    const coords = firstCommand.substring(1).trim().split(/[\s,]+/).filter(c => c && !isNaN(parseFloat(c))).map(Number);
    if (coords.length >= 2 && !isNaN(coords[0]) && !isNaN(coords[1])) {
        return {
            x: coords[0],
            y: coords[1]
        };
    }
    
    // Default center point (for 109x109 viewBox)
    return { x: 54.5, y: 54.5 };
}

// Create SVG from KanjiAPI data
function createSVGFromKanjiAPI(jsonData, character) {
    // KanjiAPI structure can vary - handle different formats
    let strokes = null;
    
    // Try different possible structures
    if (Array.isArray(jsonData.strokes)) {
        strokes = jsonData.strokes;
    } else if (jsonData.strokes && typeof jsonData.strokes === 'object') {
        // Might be an object with numeric keys
        strokes = Object.values(jsonData.strokes);
    } else if (jsonData.stroke_data) {
        strokes = jsonData.stroke_data;
    }
    
    if (!strokes || !Array.isArray(strokes) || strokes.length === 0) {
        return null;
    }
    
    // Find bounding box to create appropriate viewBox
    let minX = Infinity, minY = Infinity, maxX = -Infinity, maxY = -Infinity;
    let hasValidData = false;
    
    strokes.forEach(stroke => {
        if (Array.isArray(stroke)) {
            stroke.forEach(point => {
                if (Array.isArray(point) && point.length >= 2 && !isNaN(point[0]) && !isNaN(point[1])) {
                    hasValidData = true;
                    minX = Math.min(minX, point[0]);
                    minY = Math.min(minY, point[1]);
                    maxX = Math.max(maxX, point[0]);
                    maxY = Math.max(maxY, point[1]);
                }
            });
        }
    });
    
    if (!hasValidData) {
        return null;
    }
    
    // Use default viewBox if bounding box is invalid
    if (!isFinite(minX) || !isFinite(minY) || !isFinite(maxX) || !isFinite(maxY)) {
        minX = 0; minY = 0; maxX = 109; maxY = 109;
    }
    
    // Add padding
    const padding = 10;
    const width = maxX - minX + (padding * 2);
    const height = maxY - minY + (padding * 2);
    const viewBox = `${minX - padding} ${minY - padding} ${width} ${height}`;
    
    // Create SVG with stroke paths
    let svgContent = `<svg viewBox="${viewBox}" xmlns="http://www.w3.org/2000/svg" width="100%" height="100%">`;
    
    // Process each stroke
    strokes.forEach((stroke, index) => {
        if (!Array.isArray(stroke) || stroke.length < 2) return;
        
        // Get first valid point
        let firstPoint = null;
        for (let i = 0; i < stroke.length; i++) {
            if (Array.isArray(stroke[i]) && stroke[i].length >= 2 && !isNaN(stroke[i][0]) && !isNaN(stroke[i][1])) {
                firstPoint = stroke[i];
                break;
            }
        }
        
        if (!firstPoint) return;
        
        // Convert coordinates to path
        let pathData = `M ${firstPoint[0]} ${firstPoint[1]}`;
        for (let i = 1; i < stroke.length; i++) {
            if (Array.isArray(stroke[i]) && stroke[i].length >= 2 && !isNaN(stroke[i][0]) && !isNaN(stroke[i][1])) {
                pathData += ` L ${stroke[i][0]} ${stroke[i][1]}`;
            }
        }
        
        const strokeNumber = index + 1;
        svgContent += `<path d="${pathData}" data-stroke="${strokeNumber}" fill="none" stroke="#ffffff" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/>`;
        
        // Add background circle for better visibility
        svgContent += `<circle cx="${firstPoint[0]}" cy="${firstPoint[1]}" r="8" fill="rgba(0, 0, 0, 0.7)" stroke="#22c55e" stroke-width="1.5"/>`;
        
        // Add stroke number at start point
        svgContent += `<text x="${firstPoint[0]}" y="${firstPoint[1]}" class="stroke-number" text-anchor="middle" dominant-baseline="middle" font-size="12" font-weight="bold" fill="#22c55e" stroke="#ffffff" stroke-width="1" paint-order="stroke fill">${strokeNumber}</text>`;
    });
    
    svgContent += '</svg>';
    return svgContent;
}

// Create simple kanji display as fallback
function createSimpleKanjiDisplay(character, container, strokeCount = 0) {
    // Always show the kanji character, even if stroke order is not available
    // Try to estimate stroke count from common kanji patterns
    const estimatedStrokes = estimateStrokeCount(character);
    const displayCount = strokeCount > 0 ? strokeCount : estimatedStrokes;
    
    container.innerHTML = `
        <div style="display: flex; flex-direction: column; align-items: center; justify-content: center; height: 100%;">
            <div style="font-size: 8rem; font-weight: 700; color: #ffffff; font-family: 'Noto Sans JP', 'Hiragino Kaku Gothic ProN', 'Hiragino Sans', Meiryo, sans-serif; margin-bottom: 1rem; line-height: 1;">
                ${character}
            </div>
            ${displayCount === 0 ? '<div style="color: #94a3b8; font-size: 0.875rem; text-align: center;">Stroke order data not available<br/>Please refer to other learning resources</div>' : ''}
        </div>
    `;
    const totalStrokesSpan = document.getElementById('total-strokes');
    if (totalStrokesSpan) {
        totalStrokesSpan.textContent = displayCount.toString();
    }
}

// Estimate stroke count for common kanji (fallback)
function estimateStrokeCount(character) {
    // Common stroke counts for basic kanji - expanded list
    const commonStrokes = {
        // Numbers
        '一': 1, '二': 2, '三': 3, '四': 5, '五': 4, '六': 4, '七': 2, '八': 2, '九': 2, '十': 2,
        // Basic elements
        '日': 4, '月': 4, '水': 4, '火': 4, '木': 4, '金': 8, '土': 3,
        // Common kanji
        '人': 2, '大': 3, '小': 3, '中': 4, '上': 3, '下': 3,
        '学': 8, '生': 5, '先': 6, '駅': 14, '友': 4, '父': 4,
        '母': 5, '子': 3, '女': 3, '男': 7, '私': 7, '本': 5,
        '年': 6, '時': 10, '分': 4, '今': 4, '来': 7, '行': 6,
        '見': 7, '聞': 14, '話': 13, '語': 14, '読': 14, '書': 10,
        '食': 9, '飲': 12, '買': 12, '売': 7, '高': 10, '安': 6,
        '新': 13, '古': 5, '長': 8, '短': 12, '多': 6, '少': 4,
        '好': 6, '悪': 11, '強': 11, '弱': 10, '早': 6, '遅': 12,
        '前': 9, '後': 9, '左': 5, '右': 5, '東': 8, '西': 6,
        '南': 9, '北': 5, '外': 5, '内': 4, '間': 12, '部': 11
    };
    
    return commonStrokes[character] || 0;
}

// Initialize on page load
document.addEventListener('DOMContentLoaded', function() {
    // Close modal events
    const modal = document.getElementById('kanji-modal');
    const closeBtn = document.querySelector('.kanji-modal-close');
    
    if (closeBtn) {
        closeBtn.addEventListener('click', closeKanjiModal);
    }
    
    window.addEventListener('click', function(event) {
        if (event.target === modal) {
            closeKanjiModal();
        }
    });
    
    // Remove control buttons - no longer needed
    
    // Add click event listeners to kanji cards
    document.querySelectorAll('.kanji-card').forEach(function(card) {
        card.addEventListener('click', function() {
            const character = this.getAttribute('data-kanji');
            const onyomi = this.getAttribute('data-onyomi') || '';
            const kunyomi = this.getAttribute('data-kunyomi') || '';
            const meaning = this.getAttribute('data-meaning') || '';
            showKanjiModal(character, onyomi, kunyomi, meaning);
        });
    });
    
    // Make function global
    window.showKanjiModal = showKanjiModal;
});

