/**
 * Vocabulary Speech Functionality
 * Handles text-to-speech for vocabulary words using ResponsiveVoice
 */

(function() {
    'use strict';

    // Wait for ResponsiveVoice to be loaded
    function waitForResponsiveVoice(callback, maxAttempts) {
        maxAttempts = maxAttempts || 50; // 5 seconds max wait
        var attempts = 0;

        function check() {
            attempts++;
            if (typeof responsiveVoice !== 'undefined') {
                callback();
            } else if (attempts < maxAttempts) {
                setTimeout(check, 100);
            } else {
                console.warn('ResponsiveVoice failed to load after ' + maxAttempts + ' attempts');
            }
        }
        check();
    }

    function initVocabularySpeech() {
        // Get all speaker buttons
        const speakerButtons = document.querySelectorAll('.vocab-speaker-btn');

        if (speakerButtons.length === 0) {
            return; // No vocabulary cards on this page
        }

        speakerButtons.forEach(function(button) {
            button.addEventListener('click', function(e) {
                e.preventDefault();
                e.stopPropagation();

                const word = button.getAttribute('data-word');
                const reading = button.getAttribute('data-reading');

                // Use reading if available (hiragana/katakana), otherwise use word
                // Reading is usually better for Japanese TTS
                const textToSpeak = reading && reading.trim() ? reading.trim() : (word ? word.trim() : '');

                if (!textToSpeak) {
                    console.warn('No text to speak');
                    return;
                }

                // Stop any currently playing speech
                try {
                    responsiveVoice.cancel();
                } catch (e) {
                    // Ignore if cancel fails
                }

                // Visual feedback
                const originalColor = button.style.color || '';
                const originalTransform = button.style.transform || '';

                // Function to reset button style
                function resetButton() {
                    button.style.color = originalColor;
                    button.style.transform = originalTransform;
                }

                // Function to set active state
                function setActiveState() {
                    button.style.color = '#60a5fa';
                    button.style.transform = 'scale(1.15)';
                }

                // Try to speak with Japanese voice
                // ResponsiveVoice will automatically select a suitable voice if the specified one isn't available
                const voiceOptions = {
                    onstart: setActiveState,
                    onend: resetButton,
                    onerror: function() {
                        resetButton();
                        console.warn('Error speaking text, trying fallback');
                        // Try with default voice
                        try {
                            responsiveVoice.speak(textToSpeak, {
                                onstart: setActiveState,
                                onend: resetButton
                            });
                        } catch (err) {
                            console.error('Error with fallback voice:', err);
                            resetButton();
                        }
                    }
                };

                // Speak with Japanese voice
                // ResponsiveVoice will automatically select a suitable voice if the specified one isn't available
                try {
                    // Try Japanese Female first (most common Japanese voice in ResponsiveVoice)
                    responsiveVoice.speak(textToSpeak, 'Japanese Female', voiceOptions);
                } catch (error) {
                    console.warn('Error with Japanese Female voice, trying default:', error);
                    // Fallback: let ResponsiveVoice choose the best voice
                    try {
                        responsiveVoice.speak(textToSpeak, {
                            onstart: setActiveState,
                            onend: resetButton,
                            onerror: function() {
                                console.error('Error speaking text');
                                resetButton();
                            }
                        });
                    } catch (finalError) {
                        console.error('All voice options failed:', finalError);
                        resetButton();
                    }
                }
            });
        });
    }

    // Initialize when DOM is ready
    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', function() {
            waitForResponsiveVoice(initVocabularySpeech);
        });
    } else {
        // DOM is already ready
        waitForResponsiveVoice(initVocabularySpeech);
    }
})();

/**
 * Global function to speak Japanese text
 * Can be called from onclick handlers
 */
function speakJapanese(text) {
    if (!text || typeof text !== 'string') {
        console.warn('No text provided to speak');
        return;
    }
    
    // Wait for ResponsiveVoice to be ready
    function trySpeak(attempts) {
        attempts = attempts || 0;
        
        if (typeof responsiveVoice === 'undefined') {
            if (attempts < 20) {
                setTimeout(function() { trySpeak(attempts + 1); }, 100);
            } else {
                console.error('ResponsiveVoice not loaded');
            }
            return;
        }
        
        // Stop any currently playing speech
        try {
            responsiveVoice.cancel();
        } catch (e) {
            // Ignore
        }
        
        // Speak with Japanese Female voice
        try {
            responsiveVoice.speak(text.trim(), 'Japanese Female', {
                rate: 0.9, // Slightly slower for clarity
                pitch: 1.0,
                volume: 1.0,
                onstart: function() {
                    console.log('Speaking:', text);
                },
                onerror: function(err) {
                    console.error('Speech error:', err);
                }
            });
        } catch (error) {
            console.error('Error calling responsiveVoice.speak:', error);
        }
    }
    
    trySpeak();
}

