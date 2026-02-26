/**
 * Remove romanji from grammar, kanji, vocabulary sections
 * Removes text within parentheses () that contains romanji
 */
document.addEventListener('DOMContentLoaded', function() {
    removeRomanjiFromPage();
});

function removeRomanjiFromPage() {
    // Select all text elements that might contain romanji
    const selectors = [
        '.grammar-item .sub-title',      // Grammar titles
        '.grammar-item .example-box',    // Grammar examples
        '.vocab-item .vocab-word',       // Vocabulary words
        '.vocab-info .example-text',     // Vocabulary examples
        '.kanji-item p'                  // Kanji readings (if needed)
    ];

    selectors.forEach(selector => {
        const elements = document.querySelectorAll(selector);
        elements.forEach(element => {
            if (element.textContent) {
                // Remove content within parentheses that contains romanji
                // Pattern: (any text with latin characters)
                element.textContent = element.textContent.replace(/\s*\([^)]*[a-zA-Z][^)]*\)/g, '');
                
                // Also trim extra spaces
                element.textContent = element.textContent.trim();
            }
        });
    });

    console.log('✓ Romanji removed from page');
}

