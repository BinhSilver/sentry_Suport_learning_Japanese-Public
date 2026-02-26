/**
 * AI Chat Box - Tách biệt với AI Chatbot hiện tại
 * Chức năng: Trả lời thông tin khóa học và câu hỏi tiếng Nhật
 */

// i18n messages will be loaded from window.chatboxI18n

class AIChatBox {
    constructor() {
        this.isOpen = false;
        this.isTyping = false;
        this.init();
    }

    init() {
        this.toggleBtn = document.getElementById('aiChatboxToggle');
        this.chatContainer = document.getElementById('aiChatboxContainer');
        this.closeBtn = document.getElementById('aiChatboxClose');
        this.messagesContainer = document.getElementById('aiChatMessages');
        this.inputField = document.getElementById('aiChatInput');
        this.sendBtn = document.getElementById('aiChatSend');

        console.log('AI Chat Box initialized:', {
            toggleBtn: !!this.toggleBtn,
            chatContainer: !!this.chatContainer,
            closeBtn: !!this.closeBtn,
            messagesContainer: !!this.messagesContainer,
            inputField: !!this.inputField,
            sendBtn: !!this.sendBtn
        });

        this.bindEvents();
        this.loadI18n();
    }

    bindEvents() {
        // Toggle chat box
        if (this.toggleBtn) {
            this.toggleBtn.addEventListener('click', (e) => {
                console.log('Toggle button clicked');
                e.stopPropagation();
                this.toggle();
            });

            // Close button
            this.closeBtn.addEventListener('click', () => this.close());
        }

        // Send message
        this.sendBtn.addEventListener('click', () => this.sendMessage());
        this.inputField.addEventListener('keypress', (e) => {
            if (e.key === 'Enter') {
                this.sendMessage();
            }
        });

        // Close when clicking outside
        document.addEventListener('click', (e) => {
            if (!this.chatContainer.contains(e.target) &&
                (!this.toggleBtn || !this.toggleBtn.contains(e.target))) {
                this.close();
            }
        });
    }

    loadI18n() {
        // Load i18n messages from Thymeleaf
        if (window.chatboxI18n) {
            this.i18n = window.chatboxI18n;
        } else {
            // Fallback messages
            this.i18n = {
                welcome: 'Xin chào! Tôi là trợ lý Sentry. Hãy hỏi tôi về tiếng Nhật hoặc các khóa học nhé!',
                placeholder: 'Nhập câu hỏi của bạn...',
                typing: 'Đang trả lời...',
                error: 'Đã xảy ra lỗi. Vui lòng thử lại.',
                invalidQuestion: 'Câu hỏi không hợp lệ. Vui lòng hỏi về khóa học hoặc tiếng Nhật.',
                networkError: 'Lỗi mạng. Vui lòng kiểm tra kết nối internet.',
                premiumRequired: 'Bạn cần nâng cấp lên Premium để sử dụng tính năng AI Chatbot'
            };
        }
    }

    toggle() {
        console.log('Toggle function called, isOpen:', this.isOpen);
        if (this.isOpen) {
            this.close();
        } else {
            this.open();
        }
    }

    open() {
        this.chatContainer.classList.remove('hidden');
        this.isOpen = true;
        this.inputField.focus();
    }

    close() {
        this.chatContainer.classList.add('hidden');
        this.isOpen = false;
    }

    sendMessage() {
        const message = this.inputField.value.trim();
        if (!message || this.isTyping) return;

        this.addMessage(message, 'user');
        this.inputField.value = '';
        this.processMessage(message);
    }

    addMessage(content, type) {
        const messageDiv = document.createElement('div');
        messageDiv.className = `mb-3 ${type === 'user' ? 'text-right' : 'text-left'}`;

        const messageBubble = document.createElement('div');
        messageBubble.className = `inline-block max-w-[80%] p-3 rounded-lg text-sm ${
            type === 'user'
                ? 'bg-indigo-600 text-white'
                : type === 'error'
                ? 'bg-red-600 text-white'
                : 'bg-white/10 text-white'
        }`;

        messageBubble.textContent = content;
        messageDiv.appendChild(messageBubble);
        this.messagesContainer.appendChild(messageDiv);
        this.scrollToBottom();
    }

    async processMessage(message) {
        this.isTyping = true;
        this.addMessage(this.i18n.typing, 'ai');

        try {
            // Validate question type
            if (!this.isValidQuestion(message)) {
                this.removeTypingMessage();
                this.addMessage(this.i18n.invalidQuestion, 'error');
                return;
            }

            const response = await this.callAI(message);

            this.removeTypingMessage();
            if (response.success) {
                this.addMessage(response.response, 'ai');
            } else {
                // ✅ Check nếu cần premium - chỉ hiển thị message, không redirect
                if (response.requiresPremium) {
                    this.addMessage('🔑 ' + (response.error || this.i18n.premiumRequired), 'error');
                } else {
                    this.addMessage(response.error || this.i18n.error, 'error');
                }
            }

        } catch (error) {
            this.removeTypingMessage();
            this.addMessage(this.i18n.networkError, 'error');
        } finally {
            this.isTyping = false;
        }
    }

    isValidQuestion(message) {
        // Check if question is about courses or Japanese language
        const courseKeywords = ['khóa học', 'course', 'lesson', 'class', 'study', 'học'];
        const japaneseKeywords = ['japanese', 'tiếng nhật', 'nihongo', 'kanji', 'hiragana', 'katakana', 'jlpt', 'n5', 'n4', 'n3', 'n2', 'n1'];

        const lowerMessage = message.toLowerCase();
        const hasCourseKeywords = courseKeywords.some(keyword => lowerMessage.includes(keyword));
        const hasJapaneseKeywords = japaneseKeywords.some(keyword => lowerMessage.includes(keyword));

        return hasCourseKeywords || hasJapaneseKeywords;
    }

    async callAI(message) {
        try {
            const response = await fetch('/api/ai/chat', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'X-CSRF-TOKEN': document.querySelector('meta[name="_csrf"]')?.getAttribute('content')
                },
                body: JSON.stringify({
                    message: message,
                    jlptLevel: 'N3', // Default level for general questions
                    userLanguage: document.documentElement.lang || 'en'
                })
            });

            // ✅ Check response status trước khi parse JSON
            if (response.status === 403) {
                const errorData = await response.json();
                return {
                    success: false,
                    error: errorData.error || 'Bạn cần nâng cấp lên Premium để sử dụng tính năng AI Chatbot',
                    requiresPremium: true
                };
            }

            const data = await response.json();
            return {
                success: data.success,
                response: data.response,
                error: data.error
            };

        } catch (error) {
            return {
                success: false,
                error: this.i18n.networkError
            };
        }
    }

    removeTypingMessage() {
        const messages = this.messagesContainer.querySelectorAll('.text-left');
        messages.forEach(msg => {
            if (msg.textContent.includes(this.i18n.typing)) {
                msg.remove();
            }
        });
    }

    scrollToBottom() {
        this.messagesContainer.scrollTop = this.messagesContainer.scrollHeight;
    }
}

// Initialize when DOM is loaded
document.addEventListener('DOMContentLoaded', () => {
    console.log('DOM loaded, initializing AI Chat Box...');
    const chatBox = new AIChatBox();
    console.log('AI Chat Box instance created');
});
