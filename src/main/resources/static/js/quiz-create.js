/**
 * quiz-create.js
 * Refactored: Clean, safe, and maintainable Quiz Creation form handler
 * 
 * Improvements:
 * - Template literals with sanitization
 * - Event delegation (no memory leaks)
 * - Config object for constants
 * - CSRF helper class
 * - Map-based question tracking
 * - Separated validation functions
 * - Better code organization
 */

// =====================================================
// CONFIGURATION
// =====================================================
const QUIZ_CONFIG = {
    DEFAULT_ANSWERS_COUNT: 4,
    MAX_ANSWERS_COUNT: 4,
    MIN_ANSWERS_COUNT: 2,
    DEFAULT_TIME_LIMIT: 30,
    MIN_TIME_LIMIT: 10,
    MAX_TIME_LIMIT: 300,
    SELECTORS: {
        CSRF_TOKEN: 'meta[name="_csrf"]',
        CSRF_HEADER: 'meta[name="_csrf_header"]',
        QUIZ_FORM: '#quizCreateForm',
        QUESTIONS_CONTAINER: '#questionsContainer',
        ADD_QUESTION_BTN: '#addQuestionBtn',
        QUIZ_TITLE: '#quizTitle',
        LESSON_ID: '#lessonId',
        QUIZ_LESSON_ID: '#quizLessonId',
        LESSON_DATA: '#lessonData',
        MAIN: 'main[data-course-id]',
        BACK_LINK: '#backToLessonsLink'
    },
    MESSAGES: {
        TITLE_REQUIRED: 'Please enter a quiz title!',
        MIN_QUESTIONS: 'Please add at least one question!',
        MIN_ANSWERS: 'Each question must have at least one answer!',
        CORRECT_ANSWER_REQUIRED: 'Each question must have at least one correct answer!',
        MAX_ANSWERS: (max) => `Maximum ${max} answers per question!`,
        REMOVE_QUESTION_CONFIRM: 'Are you sure you want to remove this question? This action cannot be undone!',
        QUIZ_CREATED: 'Quiz created successfully!',
        ERROR_CREATE: 'An error occurred while creating the quiz!',
        LESSON_ID_REQUIRED: 'Lesson ID is required!'
    }
};

// =====================================================
// CSRF HELPER CLASS
// =====================================================
class CSRFHelper {
    static getToken() {
        const tokenEl = document.querySelector(QUIZ_CONFIG.SELECTORS.CSRF_TOKEN);
        return tokenEl ? tokenEl.getAttribute('content') : null;
    }

    static getHeader() {
        const headerEl = document.querySelector(QUIZ_CONFIG.SELECTORS.CSRF_HEADER);
        return headerEl ? headerEl.getAttribute('content') : 'X-CSRF-TOKEN';
    }

    static getHeaders() {
        const headers = {
            'Content-Type': 'application/json'
        };
        
        const token = this.getToken();
        const headerName = this.getHeader();
        
        if (token && headerName) {
            headers[headerName] = token;
        }
        
        return headers;
    }
}

// =====================================================
// SANITIZATION HELPER
// =====================================================
class Sanitizer {
    /**
     * Escape HTML to prevent XSS
     */
    static escapeHtml(text) {
        const div = document.createElement('div');
        div.textContent = text;
        return div.innerHTML;
    }

    /**
     * Sanitize and escape text for safe HTML insertion
     */
    static sanitize(text) {
        if (typeof text !== 'string') return '';
        return this.escapeHtml(text.trim());
    }
}

// =====================================================
// QUESTION MANAGER (Map-based tracking)
// =====================================================
class QuestionManager {
    constructor() {
        this.questions = new Map(); // Map<index, questionElement>
        this.nextIndex = 1;
    }

    getNextIndex() {
        return this.nextIndex;
    }

    getQuestion(index) {
        return this.questions.get(index);
    }

    add(questionElement) {
        const index = this.nextIndex;
        this.questions.set(index, questionElement);
        questionElement.dataset.questionIndex = index;
        this.nextIndex++; // Increment AFTER adding
        return index;
    }

    remove(index) {
        this.questions.delete(index);
        this.updateIndices();
    }

    getAll() {
        return Array.from(this.questions.values());
    }

    getCount() {
        return this.questions.size;
    }

    /**
     * Update question indices after removal
     */
    updateIndices() {
        const questions = this.getAll();
        questions.forEach((q, idx) => {
            const newIndex = idx + 1;
            const header = q.querySelector('.question-header h3');
            if (header) {
                header.textContent = `Question ${newIndex}`;
            }
            // Update data attributes
            q.dataset.questionIndex = newIndex;
            const removeBtn = q.querySelector('.btn-remove-question');
            if (removeBtn) {
                removeBtn.dataset.questionIndex = newIndex;
            }
            const answersContainer = q.querySelector('.answers-container');
            if (answersContainer) {
                answersContainer.dataset.questionIndex = newIndex;
            }
            const addAnswerBtn = q.querySelector('.btn-add-answer');
            if (addAnswerBtn) {
                addAnswerBtn.dataset.questionIndex = newIndex;
            }
            // Update form field names
            const questionTextArea = q.querySelector('textarea[name^="questionText_"]');
            if (questionTextArea) {
                questionTextArea.name = `questionText_${newIndex}`;
            }
            // Time limit is now at quiz level, not question level
            // Update answer field names
            const answerInputs = q.querySelectorAll('input[name^="answerText_"]');
            answerInputs.forEach((input, ansIdx) => {
                input.name = `answerText_${newIndex}_${ansIdx + 1}`;
            });
            // Update radio button names
            const radioButtons = q.querySelectorAll('input[name^="correctAnswer_"]');
            radioButtons.forEach(radio => {
                radio.name = `correctAnswer_${newIndex}`;
            });
        });
        
        // Rebuild map with new indices
        const newMap = new Map();
        questions.forEach((q, idx) => {
            newMap.set(idx + 1, q);
        });
        this.questions = newMap;
        this.nextIndex = questions.length + 1;
    }
}

// =====================================================
// TEMPLATE FUNCTIONS
// =====================================================
class QuizTemplates {
    /**
     * Create question HTML template
     */
    static createQuestion(index) {
        const sanitizedIndex = Sanitizer.sanitize(index.toString());
        return `
            <div class="question-item" data-question-index="${sanitizedIndex}">
                <div class="question-header">
                    <h3>Question ${sanitizedIndex}</h3>
                    <button type="button" class="btn-remove-question" data-question-index="${sanitizedIndex}">Remove</button>
                </div>
                <div class="form-group">
                    <label>Question Text:</label>
                    <textarea name="questionText_${sanitizedIndex}" required placeholder="Enter question text..."></textarea>
                </div>
                <div class="answers-container" data-question-index="${sanitizedIndex}">
                    <!-- Answers will be added here -->
                </div>
                <button type="button" class="btn-add-answer" data-question-index="${sanitizedIndex}">+ Add Answer</button>
            </div>
        `;
    }

    /**
     * Create answer HTML template
     */
    static createAnswer(questionIndex, answerNumber) {
        const sanitizedQIndex = Sanitizer.sanitize(questionIndex.toString());
        const sanitizedANumber = Sanitizer.sanitize(answerNumber.toString());
        return `
            <div class="answer-item" data-answer-number="${sanitizedANumber}">
                <div class="answer-content">
                    <input type="text" name="answerText_${sanitizedQIndex}_${sanitizedANumber}" 
                           placeholder="Enter answer ${sanitizedANumber}..." required>
                    <label class="checkbox-label">
                        <input type="radio" name="correctAnswer_${sanitizedQIndex}" 
                               value="${sanitizedANumber}" required>
                        <span>Correct Answer</span>
                    </label>
                    <button type="button" class="btn-remove-answer" data-question-index="${sanitizedQIndex}">Remove</button>
                </div>
            </div>
        `;
    }
}

// =====================================================
// VALIDATION FUNCTIONS
// =====================================================
class QuizValidator {
    /**
     * Validate quiz title
     */
    static validateTitle(title) {
        return title && title.trim().length > 0;
    }

    /**
     * Validate question has at least one answer
     */
    static validateQuestionHasAnswers(questionElement) {
        const answerItems = questionElement.querySelectorAll('.answer-item');
        return answerItems.length >= QUIZ_CONFIG.MIN_ANSWERS_COUNT;
    }

    /**
     * Validate question has at least one correct answer
     */
    static validateQuestionHasCorrectAnswer(questionElement) {
        const questionIndex = questionElement.dataset.questionIndex;
        const correctAnswerInput = questionElement.querySelector(
            `input[name="correctAnswer_${questionIndex}"]:checked`
        );
        return correctAnswerInput !== null;
    }

    /**
     * Validate a single question
     */
    static validateQuestion(questionElement) {
        const questionTextInput = questionElement.querySelector('textarea[required]');
        const questionText = questionTextInput ? questionTextInput.value.trim() : '';

        if (!questionText) {
            return { valid: false, message: 'Question text is required!' };
        }

        if (!this.validateQuestionHasAnswers(questionElement)) {
            return { valid: false, message: QUIZ_CONFIG.MESSAGES.MIN_ANSWERS };
        }

        if (!this.validateQuestionHasCorrectAnswer(questionElement)) {
            return { valid: false, message: QUIZ_CONFIG.MESSAGES.CORRECT_ANSWER_REQUIRED };
        }

        return { valid: true };
    }

    /**
     * Validate all questions
     */
    static validateAllQuestions(questionManager) {
        if (questionManager.getCount() === 0) {
            return { valid: false, message: QUIZ_CONFIG.MESSAGES.MIN_QUESTIONS };
        }

        const questions = questionManager.getAll();
        for (const question of questions) {
            const result = this.validateQuestion(question);
            if (!result.valid) {
                return result;
            }
        }

        return { valid: true };
    }
}

// =====================================================
// DATA COLLECTION
// =====================================================
class QuizDataCollector {
    /**
     * Collect all questions data from form
     */
    static collectQuestions(questionManager) {
        const questions = [];
        const questionElements = questionManager.getAll();

        // Get quiz time limit from form
        const quizTimeLimitInput = document.getElementById('quizTimeLimit');
        const quizTimeLimit = quizTimeLimitInput ? parseInt(quizTimeLimitInput.value) : QUIZ_CONFIG.DEFAULT_TIME_LIMIT;
        const timeLimit = quizTimeLimit || QUIZ_CONFIG.DEFAULT_TIME_LIMIT;

        questionElements.forEach((questionElement) => {
            const questionIndex = questionElement.dataset.questionIndex;
            const questionTextInput = questionElement.querySelector(`textarea[name="questionText_${questionIndex}"]`);
            const correctAnswerValue = questionElement.querySelector(
                `input[name="correctAnswer_${questionIndex}"]:checked`
            )?.value;

            if (!questionTextInput || !questionTextInput.value.trim()) {
                return; // Skip empty questions
            }

            const questionText = questionTextInput.value.trim();

            const answers = [];
            const answerItems = questionElement.querySelectorAll('.answer-item');

            answerItems.forEach((answerItem, ansIndex) => {
                const answerTextInput = answerItem.querySelector('input[type="text"]');
                if (!answerTextInput || !answerTextInput.value.trim()) {
                    return; // Skip empty answers
                }

                const answerNumber = ansIndex + 1;
                answers.push({
                    text: answerTextInput.value.trim(),
                    isCorrect: answerNumber.toString() === correctAnswerValue,
                    answerNumber: answerNumber
                });
            });

            if (answers.length > 0) {
                questions.push({
                    questionText: questionText,
                    timeLimit: timeLimit,
                    answers: answers
                });
            }
        });

        return questions;
    }
}



// =====================================================
// QUIZ FORM HANDLER
// =====================================================
class QuizFormHandler {
    constructor() {
        this.questionManager = new QuestionManager();
        this.questionsContainer = null;
        this.init();
    }

    init() {
        document.addEventListener('DOMContentLoaded', () => {
            this.setupElements();
            this.setupEventListeners();
            this.initializeForm();
            
            // Navigation guards removed per new business rule:
            // user can freely go back/edit lesson; enforcement happens on manage-lessons & course detail.
        });
    }

    setupElements() {
        this.questionsContainer = document.querySelector(QUIZ_CONFIG.SELECTORS.QUESTIONS_CONTAINER);
    }

    setupEventListeners() {
        // Add question button
        const addQuestionBtn = document.querySelector(QUIZ_CONFIG.SELECTORS.ADD_QUESTION_BTN);
        if (addQuestionBtn) {
            addQuestionBtn.addEventListener('click', (e) => {
                e.preventDefault();
                e.stopPropagation();
                
                // Kiểm tra xem có đang ở edit mode không (từ quiz-form.js)
                // Nếu có editingQuizId, để quiz-form.js xử lý
                if (typeof window.editingQuizId !== 'undefined' && window.editingQuizId !== null) {
                    return; // Để quiz-form.js xử lý edit mode
                }
                
                this.addQuestion();
            });
        }

        // Form submission
        const quizForm = document.querySelector(QUIZ_CONFIG.SELECTORS.QUIZ_FORM);
        if (quizForm) {
            quizForm.addEventListener('submit', (e) => this.handleSubmit(e));
        }


        // Event delegation for dynamic elements
        if (this.questionsContainer) {
            // Remove question button
            this.questionsContainer.addEventListener('click', (e) => {
                if (e.target.classList.contains('btn-remove-question')) {
                    const questionIndex = parseInt(e.target.dataset.questionIndex);
                    this.removeQuestion(questionIndex);
                }
            });

            // Add answer button
            this.questionsContainer.addEventListener('click', (e) => {
                if (e.target.classList.contains('btn-add-answer')) {
                    const questionIndex = parseInt(e.target.dataset.questionIndex);
                    this.addAnswer(questionIndex);
                }
            });

            // Remove answer button
            this.questionsContainer.addEventListener('click', (e) => {
                if (e.target.classList.contains('btn-remove-answer')) {
                    const answerItem = e.target.closest('.answer-item');
                    if (answerItem) {
                        answerItem.remove();
                    }
                }
            });
        }
    }

    initializeForm() {
        // Không tự động thêm question ở đây
        // Question sẽ được thêm khi form được hiển thị (trong showQuizForm)
    }
    
    /**
     * Khởi tạo form khi được hiển thị (gọi từ showQuizForm)
     */
    initializeWhenShown() {
        if (!this.questionsContainer) return;
        
        // Clear existing questions
        this.questionsContainer.innerHTML = '';
        this.questionManager = new QuestionManager();
        
        // Thêm question đầu tiên
        this.addQuestion();
    }

    addQuestion() {
        if (!this.questionsContainer) return;

        // Get next index from manager BEFORE creating template
        const index = this.questionManager.getNextIndex();
        const questionHtml = QuizTemplates.createQuestion(index);
        
        // Use insertAdjacentHTML for safe insertion
        const tempDiv = document.createElement('div');
        tempDiv.innerHTML = questionHtml.trim();
        const questionElement = tempDiv.firstElementChild;

        // Add to manager FIRST (will set dataset.questionIndex correctly)
        const actualIndex = this.questionManager.add(questionElement);
        
        // Update the question number in the header to match actual index
        const header = questionElement.querySelector('.question-header h3');
        if (header) {
            header.textContent = `Question ${actualIndex}`;
        }
        
        // Update all data attributes to use actual index
        questionElement.dataset.questionIndex = actualIndex;
        const removeBtn = questionElement.querySelector('.btn-remove-question');
        if (removeBtn) {
            removeBtn.dataset.questionIndex = actualIndex;
        }
        const answersContainer = questionElement.querySelector('.answers-container');
        if (answersContainer) {
            answersContainer.dataset.questionIndex = actualIndex;
        }
        const addAnswerBtn = questionElement.querySelector('.btn-add-answer');
        if (addAnswerBtn) {
            addAnswerBtn.dataset.questionIndex = actualIndex;
        }
        
        // Update form field names to use actual index
        const questionTextArea = questionElement.querySelector('textarea[name^="questionText_"]');
        if (questionTextArea) {
            questionTextArea.name = `questionText_${actualIndex}`;
        }
        // Time limit is now at quiz level, not question level

        this.questionsContainer.appendChild(questionElement);

        // Add default answers using actual index
        for (let i = 1; i <= QUIZ_CONFIG.DEFAULT_ANSWERS_COUNT; i++) {
            this.addAnswer(actualIndex);
        }
    }

    addAnswer(questionIndex) {
        const questionElement = this.questionManager.getQuestion(questionIndex);
        if (!questionElement) return;

        const answersContainer = questionElement.querySelector('.answers-container');
        if (!answersContainer) return;

        const answerCount = answersContainer.children.length + 1;
        if (answerCount > QUIZ_CONFIG.MAX_ANSWERS_COUNT) {
            alert(QUIZ_CONFIG.MESSAGES.MAX_ANSWERS(QUIZ_CONFIG.MAX_ANSWERS_COUNT));
            return;
        }

        const answerHtml = QuizTemplates.createAnswer(questionIndex, answerCount);
        
        // Use insertAdjacentHTML for safe insertion
        const tempDiv = document.createElement('div');
        tempDiv.innerHTML = answerHtml.trim();
        const answerElement = tempDiv.firstElementChild;

        answersContainer.appendChild(answerElement);
    }

    removeQuestion(questionIndex) {
        if (!confirm(QUIZ_CONFIG.MESSAGES.REMOVE_QUESTION_CONFIRM)) {
            return;
        }

        const questionElement = this.questionManager.getQuestion(questionIndex);
        if (questionElement) {
            questionElement.remove();
            this.questionManager.remove(questionIndex);
        }
    }


    async handleSubmit(e) {
        e.preventDefault();
        e.stopPropagation();

        // Kiểm tra xem có đang ở edit mode không (từ quiz-form.js)
        // Nếu có editingQuizId trong window scope, để quiz-form.js xử lý
        if (typeof window.editingQuizId !== 'undefined' && window.editingQuizId !== null) {
            return; // Để quiz-form.js xử lý edit mode
        }

        // Validate title
        const quizTitleInput = document.querySelector(QUIZ_CONFIG.SELECTORS.QUIZ_TITLE);
        const quizTitle = quizTitleInput ? quizTitleInput.value.trim() : '';

        if (!QuizValidator.validateTitle(quizTitle)) {
            alert(QUIZ_CONFIG.MESSAGES.TITLE_REQUIRED);
            return;
        }

        // Validate questions
        const validationResult = QuizValidator.validateAllQuestions(this.questionManager);
        if (!validationResult.valid) {
            alert(validationResult.message);
            return;
        }

        // Get lesson ID
        const lessonId = this.getLessonId();
        if (!lessonId) {
            alert(QUIZ_CONFIG.MESSAGES.LESSON_ID_REQUIRED);
            return;
        }

        // Collect data
        const questions = QuizDataCollector.collectQuestions(this.questionManager);
        const requestData = {
            lessonId: parseInt(lessonId),
            title: quizTitle,
            questions: questions
        };

        // Submit
        try {
            const response = await fetch('/api/quiz/create', {
                method: 'POST',
                headers: CSRFHelper.getHeaders(),
                credentials: 'include',
                body: JSON.stringify(requestData)
            });

            const result = await response.json();

            if (result.success) {
                alert(QUIZ_CONFIG.MESSAGES.QUIZ_CREATED);
                this.handleSuccess();
            } else {
                alert('Error: ' + (result.message || 'Failed to create quiz'));
            }
        } catch (error) {
            console.error('Error:', error);
            alert(QUIZ_CONFIG.MESSAGES.ERROR_CREATE);
        }
    }

    getLessonId() {
        const lessonIdInput = document.querySelector(QUIZ_CONFIG.SELECTORS.LESSON_ID);
        const quizLessonIdInput = document.querySelector(QUIZ_CONFIG.SELECTORS.QUIZ_LESSON_ID);
        const lessonId = (lessonIdInput?.value || quizLessonIdInput?.value || null);
        return lessonId;
    }

    getCourseId() {
        const lessonDataEl = document.querySelector(QUIZ_CONFIG.SELECTORS.LESSON_DATA);
        if (lessonDataEl) {
            try {
                const lessonData = JSON.parse(lessonDataEl.textContent || '{}');
                return lessonData.courseId || lessonData.course?.courseID || null;
            } catch (e) {
                console.error('Cannot parse lessonData JSON', e);
            }
        }

        const main = document.querySelector('main[data-course-id]');
        return main ? main.dataset.courseId : null;
    }

    handleSuccess() {
        const lessonId = this.getLessonId();
        const courseId = this.getCourseId();

        // Đã tạo / cập nhật quiz thành công => lesson này coi như đã có quiz
        if (typeof window.__setLessonHasQuiz === 'function') {
            window.__setLessonHasQuiz(true);
        }

        // Nghiệp vụ mới: sau khi tạo quiz xong, chuyển về trang xem khóa học
        if (courseId) {
            // Trang chi tiết khóa học (teacher/student)
            window.location.href = `/courses/detail/${courseId}`;
        } else if (courseId && lessonId) {
            // Fallback: quay về lesson detail nếu cần
            window.location.href = `/courses/${courseId}/lessons/${lessonId}/detail`;
        } else {
            window.location.href = '/courses';
        }
    }
}

// =====================================================
// NAVIGATION GUARDS: ENSURE QUIZ IS CREATED BEFORE LEAVING (FOR NEW LESSONS)
// =====================================================
QuizFormHandler.prototype.setupNavigationGuards = function () {
    const main = document.querySelector(QUIZ_CONFIG.SELECTORS.MAIN);
    if (!main) return;

    const backMsg = main.getAttribute('data-msg-back-without-quiz') ||
        'This lesson has no quiz yet. Please create a quiz before leaving this page.';
    const lessonId = main.getAttribute('data-lesson-id');
    if (!lessonId) return;

    let hasQuizForLesson = false;

    // Check current quizzes for this lesson
    fetch(`/api/quiz/lesson/${lessonId}`)
        .then(res => res.json())
        .then(data => {
            if (data && data.success && Array.isArray(data.data) && data.data.length > 0) {
                hasQuizForLesson = true;
            } else {
                hasQuizForLesson = false;
            }
        })
        .catch(err => {
            console.error('Error checking quizzes for lesson:', err);
        });

    // Expose helpers globally so other code can update flag
    window.__lessonHasQuiz = () => hasQuizForLesson;
    window.__setLessonHasQuiz = (value) => { hasQuizForLesson = !!value; };

    // Guard for "Back to lessons" button
    const backLink = document.querySelector(QUIZ_CONFIG.SELECTORS.BACK_LINK);
    if (backLink) {
        backLink.addEventListener('click', function (e) {
            if (!hasQuizForLesson) {
                e.preventDefault();
                alert(backMsg);
            }
        });
    }

    // Allow navigating to edit-lesson page (user wants to adjust lesson content)
    const editLessonLink = document.querySelector(QUIZ_CONFIG.SELECTORS.EDIT_LESSON_LINK);
    if (editLessonLink) {
        editLessonLink.addEventListener('click', function () {
            // Tắt guard beforeunload cho lần điều hướng này
            window.__lessonGuardDisabled = true;
        });
    }

    // Warn when user tries to close/refresh or use browser back
    window.addEventListener('beforeunload', function (e) {
        // Nếu guard đang tắt (đi qua Edit Lesson) thì không cảnh báo
        if (window.__lessonGuardDisabled) {
            return;
        }

        if (!hasQuizForLesson) {
            e.preventDefault();
            e.returnValue = '';
            return '';
        }
    });
};

// =====================================================
// INITIALIZE
// =====================================================
const quizFormHandler = new QuizFormHandler();
