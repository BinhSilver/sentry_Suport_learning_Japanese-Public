// Quiz Form JavaScript

// Constants
const DEFAULT_ANSWERS_COUNT = 4;
const MAX_ANSWERS_COUNT = 4;
const DEFAULT_TIME_LIMIT = 30;
const MIN_TIME_LIMIT = 10;
const MAX_TIME_LIMIT = 300;

document.addEventListener('DOMContentLoaded', function() {
    const createQuizBtn = document.getElementById('createQuizBtn');
    // Tìm form quiz - có thể là createQuizForm (old) hoặc quizFormSection/quizCreateForm (manage-lessons)
    const createQuizForm = document.getElementById('createQuizForm') || document.getElementById('quizFormSection');
    const quizList = document.getElementById('quizList');
    const quizForm = document.getElementById('quizForm') || document.getElementById('quizCreateForm');
    const addQuestionBtn = document.getElementById('addQuestionBtn');
    const cancelQuizBtn = document.getElementById('cancelQuizBtn');
    const questionsContainer = document.getElementById('questionsContainer');
    
    let questionCount = 0;
    let editingQuizId = null; // Lưu quizId đang edit
    // Expose editingQuizId to window để quiz-create.js có thể kiểm tra
    window.editingQuizId = null;
    
    // Lấy lessonId từ URL hoặc từ input
    function getLessonId() {
        // Thử lấy từ URL trước
        const path = window.location.pathname;
        const match = path.match(/\/lessons\/detail\/(\d+)/);
        if (match) {
            return parseInt(match[1]);
        }
        
        // Nếu không có trong URL, lấy từ input quizLessonId
        const quizLessonIdInput = document.getElementById('quizLessonId');
        if (quizLessonIdInput && quizLessonIdInput.value) {
            return parseInt(quizLessonIdInput.value);
        }
        
        return null;
    }
    
    // Function để lấy lessonId động (có thể thay đổi khi form quiz được mở)
    function getCurrentLessonId() {
        return getLessonId();
    }
    
    // Function để lấy courseId từ data attribute hoặc URL
    function getCourseId() {
        // Thử lấy từ data attribute của main element
        const main = document.querySelector('main[data-course-id]');
        if (main && main.dataset.courseId) {
            return parseInt(main.dataset.courseId);
        }
        
        // Nếu không có, thử lấy từ URL
        const path = window.location.pathname;
        const match = path.match(/\/courses\/(\d+)/);
        if (match) {
            return parseInt(match[1]);
        }
        
        return null;
    }
    
    let lessonId = getLessonId();

    // Hiển thị/ẩn form tạo quiz
    if (createQuizBtn) {
        createQuizBtn.addEventListener('click', function() {
            editingQuizId = null; // Reset editing mode
            createQuizForm.style.display = createQuizForm.style.display === 'none' ? 'block' : 'none';
            if (createQuizForm.style.display === 'block') {
                resetForm();
                addQuestion(); // Thêm câu hỏi đầu tiên
            }
        });
    }

    if (cancelQuizBtn) {
        cancelQuizBtn.addEventListener('click', function() {
            createQuizForm.style.display = 'none';
            resetForm();
        });
    }

    // Reset form
    function resetForm(keepEditingMode = false) {
        quizForm.reset();
        questionsContainer.innerHTML = '';
        questionCount = 0;
        if (!keepEditingMode) {
            editingQuizId = null;
            window.editingQuizId = null; // Update window scope
            // Đổi lại text button submit
            const submitBtn = quizForm ? quizForm.querySelector('button[type="submit"]') : null;
            if (submitBtn) {
                submitBtn.textContent = 'Tạo Quiz';
            }
        }
    }

    // Thêm câu hỏi mới
    if (addQuestionBtn) {
        addQuestionBtn.addEventListener('click', function(e) {
            e.preventDefault();
            e.stopPropagation();
            
            // Nếu đang edit mode, chỉ quiz-form.js xử lý
            // Nếu không edit và có quiz-create.js handler, để nó xử lý
            if (!editingQuizId && typeof quizFormHandler !== 'undefined' && quizFormHandler) {
                return; // Để quiz-create.js xử lý
            }
            
            addQuestion();
        });
    }

    function addQuestion() {
        questionCount++;
        const questionDiv = document.createElement('div');
        questionDiv.className = 'question-item';
        questionDiv.dataset.questionIndex = questionCount;

        // Đếm số câu hỏi hiện có để hiển thị số thứ tự đúng
        const currentQuestionCount = questionsContainer.querySelectorAll('.question-item').length + 1;

        questionDiv.innerHTML = `
            <div class="question-header">
                <h3>Câu hỏi ${currentQuestionCount}</h3>
                <button type="button" class="btn-remove-question" onclick="removeQuestion(${questionCount})">Xóa</button>
            </div>
            <div class="form-group">
                <label>Nội dung câu hỏi:</label>
                <textarea name="questionText_${questionCount}" required placeholder="Nhập nội dung câu hỏi..."></textarea>
            </div>
            <div class="answers-container" id="answers_${questionCount}">
                <!-- Đáp án sẽ được thêm ở đây -->
            </div>
            <button type="button" class="btn-add-answer" onclick="addAnswer(${questionCount})">Thêm đáp án</button>
        `;

        questionsContainer.appendChild(questionDiv);
        
        // Thêm đáp án mặc định
        for (let i = 1; i <= DEFAULT_ANSWERS_COUNT; i++) {
            addAnswer(questionCount);
        }
        
        // Cập nhật lại số thứ tự của tất cả câu hỏi để đảm bảo đúng
        updateQuestionNumbers();
    }

    // Thêm đáp án cho câu hỏi
    window.addAnswer = function(questionIndex) {
        const answersContainer = document.getElementById(`answers_${questionIndex}`);
        if (!answersContainer) return;

        const answerCount = answersContainer.children.length + 1;
        if (answerCount > MAX_ANSWERS_COUNT) {
            alert(`Tối đa ${MAX_ANSWERS_COUNT} đáp án cho mỗi câu hỏi!`);
            return;
        }

        const answerDiv = document.createElement('div');
        answerDiv.className = 'answer-item';
        answerDiv.innerHTML = `
            <div class="answer-content">
                <input type="text" name="answerText_${questionIndex}_${answerCount}" 
                       placeholder="Nhập đáp án ${answerCount}..." required>
                <label class="checkbox-label">
                    <input type="radio" name="correctAnswer_${questionIndex}" value="${answerCount}" required>
                    <span>Đáp án đúng</span>
                </label>
                <button type="button" class="btn-remove-answer" onclick="removeAnswer(this)">Xóa</button>
            </div>
        `;

        answersContainer.appendChild(answerDiv);
    };

    // Xóa đáp án
    window.removeAnswer = function(button) {
        const answerItem = button.closest('.answer-item');
        if (answerItem) {
            answerItem.remove();
        }
    };

    // Xóa câu hỏi
    window.removeQuestion = function(questionIndex) {
        if (!confirm('Bạn có chắc muốn xóa câu hỏi này? Hành động này không thể hoàn tác!')) {
            return;
        }
        
        const questionItem = document.querySelector(`[data-question-index="${questionIndex}"]`);
        if (questionItem) {
            questionItem.remove();
            // Cập nhật lại số thứ tự
            updateQuestionNumbers();
        }
    };

    // Cập nhật số thứ tự câu hỏi
    function updateQuestionNumbers() {
        const questions = questionsContainer.querySelectorAll('.question-item');
        questions.forEach((q, index) => {
            const header = q.querySelector('.question-header h3');
            if (header) {
                header.textContent = `Câu hỏi ${index + 1}`;
            }
        });
    }

    // Xử lý submit form
    if (quizForm) {
        quizForm.addEventListener('submit', async function(e) {
            e.preventDefault();
            e.stopPropagation(); // Ngăn các event listener khác chạy

            // Nếu đang edit, chỉ xử lý trong quiz-form.js
            // Nếu không phải edit mode và có quiz-create.js handler, để nó xử lý
            if (!editingQuizId && typeof quizFormHandler !== 'undefined' && quizFormHandler) {
                // Để quiz-create.js xử lý nếu đang ở create mode
                return;
            }

            const quizTitleInput = document.getElementById('quizTitle');
            if (!quizTitleInput) {
                console.error('quizTitle input not found');
                return;
            }
            
            const quizTitle = quizTitleInput.value;
            if (!quizTitle.trim()) {
                alert('Vui lòng nhập tiêu đề quiz!');
                return;
            }

            const questions = collectQuestionsData();
            if (questions.length === 0) {
                alert('Vui lòng thêm ít nhất một câu hỏi!');
                return;
            }

            // Validate mỗi câu hỏi có đáp án đúng
            for (let q of questions) {
                if (!q.answers || q.answers.length === 0) {
                    alert('Mỗi câu hỏi phải có ít nhất một đáp án!');
                    return;
                }
                const hasCorrect = q.answers.some(a => a.isCorrect);
                if (!hasCorrect) {
                    alert('Mỗi câu hỏi phải có ít nhất một đáp án đúng!');
                    return;
                }
            }

            const requestData = {
                lessonId: lessonId,
                title: quizTitle,
                questions: questions
            };

            try {
                const csrfToken = getCsrfToken();
                const csrfHeader = getCsrfHeader();
                const headers = {
                    'Content-Type': 'application/json'
                };
                
                if (csrfToken && csrfHeader) {
                    headers[csrfHeader] = csrfToken;
                }

                // Xác định URL và method dựa trên chế độ edit hay create
                const url = editingQuizId ? `/api/quiz/${editingQuizId}` : '/api/quiz/create';
                const method = editingQuizId ? 'PUT' : 'POST';

                const response = await fetch(url, {
                    method: method,
                    headers: headers,
                    credentials: 'include', // Gửi cookies (session)
                    body: JSON.stringify(requestData)
                });

                const result = await response.json();

                if (result.success) {
                    alert(editingQuizId ? 'Cập nhật quiz thành công!' : 'Tạo quiz thành công!');
                    if (createQuizForm) {
                        createQuizForm.style.display = 'none';
                    }
                    resetForm();
                    loadQuizzes(); // Tải lại danh sách quiz
                } else {
                    alert('Lỗi: ' + result.message);
                }
            } catch (error) {
                console.error('Error:', error);
                alert('Có lỗi xảy ra khi ' + (editingQuizId ? 'cập nhật' : 'tạo') + ' quiz!');
            }
        });
    }

    // Thu thập dữ liệu câu hỏi từ form
    function collectQuestionsData() {
        const questions = [];
        const questionItems = questionsContainer.querySelectorAll('.question-item');

        // Get quiz time limit from form (quiz level, not question level)
        const quizTimeLimitInput = document.getElementById('quizTimeLimit');
        const quizTimeLimit = quizTimeLimitInput ? parseInt(quizTimeLimitInput.value) : DEFAULT_TIME_LIMIT;
        const timeLimit = quizTimeLimit || DEFAULT_TIME_LIMIT;

        questionItems.forEach((item, index) => {
            const questionIndex = item.dataset.questionIndex;
            const questionText = item.querySelector(`textarea[name="questionText_${questionIndex}"]`).value;
            const correctAnswerValue = item.querySelector(`input[name="correctAnswer_${questionIndex}"]:checked`)?.value;

            if (!questionText.trim()) return; // Bỏ qua câu hỏi trống

            // Lấy questionId từ data attribute (nếu có - khi edit)
            const questionId = item.dataset.questionId ? parseInt(item.dataset.questionId) : null;

            const answers = [];
            const answerItems = item.querySelectorAll('.answer-item');
            
            answerItems.forEach((answerItem, ansIndex) => {
                const answerText = answerItem.querySelector('input[type="text"]').value;
                if (!answerText.trim()) return; // Bỏ qua đáp án trống

                // Lấy answerId từ data attribute (nếu có - khi edit)
                const answerId = answerItem.dataset.answerId ? parseInt(answerItem.dataset.answerId) : null;

                answers.push({
                    answerId: answerId,  // Gửi answerId nếu có (khi edit)
                    text: answerText,
                    isCorrect: (ansIndex + 1).toString() === correctAnswerValue,
                    answerNumber: ansIndex + 1
                });
            });

            if (answers.length > 0) {
                questions.push({
                    questionId: questionId,  // Gửi questionId nếu có (khi edit)
                    questionText: questionText,
                    timeLimit: timeLimit,
                    answers: answers
                });
            }
        });

        return questions;
    }

    // Lấy CSRF token
    function getCsrfToken() {
        const token = document.querySelector('meta[name="_csrf"]');
        return token ? token.getAttribute('content') : '';
    }

    // Lấy CSRF header name
    function getCsrfHeader() {
        const header = document.querySelector('meta[name="_csrf_header"]');
        return header ? header.getAttribute('content') : 'X-CSRF-TOKEN';
    }

    // Tải danh sách quiz
    function loadQuizzes() {
        const currentLessonId = getCurrentLessonId();
        if (!currentLessonId) return;

        fetch(`/api/quiz/lesson/${currentLessonId}`)
            .then(response => response.json())
            .then(data => {
                if (data.success && data.data && data.data.length > 0) {
                    displayQuizzes(data.data);
                } else {
                    quizList.innerHTML = '<div class="lesson-section-empty">No quizzes yet.</div>';
                }
            })
            .catch(error => {
                console.error('Error loading quizzes:', error);
                quizList.innerHTML = '<div class="lesson-section-empty">Không thể tải danh sách quiz.</div>';
            });
    }

    // Hiển thị danh sách quiz
    function displayQuizzes(quizzes) {
        // Check xem user có phải Teacher/Admin không
        // Cách 1: Check từ window.isTeacherOrAdmin (được set từ Thymeleaf)
        // Cách 2: Check xem có nút "Tạo Quiz" không (chỉ Teacher/Admin mới có)
        const createQuizBtn = document.getElementById('createQuizBtn');
        const isTeacherOrAdmin = (typeof window.isTeacherOrAdmin !== 'undefined' && window.isTeacherOrAdmin) ||
                                 (createQuizBtn !== null && createQuizBtn.offsetParent !== null);
        
        quizList.innerHTML = quizzes.map(quiz => {
            const editBtn = isTeacherOrAdmin ? 
                `<a href="/quiz/edit/${quiz.quizId}" class="btn btn-secondary">Edit</a>` : '';
            
            // Nghiệp vụ mới: giáo viên không được phép xóa quiz nữa
            // nên không render nút Xóa trong UI
            return `
                <div class="quiz-item">
                    <h3>${quiz.title}</h3>
                    <p>Số câu hỏi: ${quiz.questions ? quiz.questions.length : 0}</p>
                    <div class="quiz-actions">
                        <a href="/quiz/${quiz.quizId}" class="btn-view-quiz">Làm Quiz</a>
                        ${editBtn}
                    </div>
                </div>
            `;
        }).join('');
    }

    // Edit quiz
    window.editQuiz = async function(quizId) {
        try {
            editingQuizId = quizId;
            window.editingQuizId = quizId; // Update window scope để quiz-create.js biết đang edit
            
            const response = await fetch(`/api/quiz/${quizId}`, {
                method: 'GET',
                credentials: 'include'
            });

            const data = await response.json();
            if (data.success && data.data) {
                const quiz = data.data;
                
                // Nếu đang ở manage-lessons page, cần set lessonId và mở form section
                const quizFormSection = document.getElementById('quizFormSection');
                const quizLessonIdInput = document.getElementById('quizLessonId');
                const quizLessonTitle = document.getElementById('quizLessonTitle');
                
                if (quizFormSection && quizLessonIdInput && quiz.lessonId) {
                    // Set lessonId
                    quizLessonIdInput.value = quiz.lessonId;
                    // Trigger change event để update lessonId trong quiz-form.js
                    quizLessonIdInput.dispatchEvent(new Event('input', { bubbles: true }));
                    
                    // Set lesson title nếu có
                    if (quizLessonTitle) {
                        // Có thể cần load lesson để lấy title, nhưng tạm thời dùng quiz title
                        quizLessonTitle.textContent = quiz.title || 'Lesson';
                    }
                    
                    // Mở form section
                    quizFormSection.style.display = 'block';
                    quizFormSection.scrollIntoView({ behavior: 'smooth', block: 'start' });
                } else if (createQuizForm) {
                    // Fallback cho old form (nếu có)
                    createQuizForm.style.display = 'block';
                    createQuizForm.scrollIntoView({ behavior: 'smooth' });
                }
                
                // Load quiz data vào form
                loadQuizToForm(quiz);
            } else {
                alert('Không thể tải dữ liệu quiz!');
            }
        } catch (error) {
            console.error('Error loading quiz:', error);
            alert('Có lỗi xảy ra khi tải quiz!');
        }
    };

    // Load quiz data vào form
    function loadQuizToForm(quiz) {
        // Đảm bảo questionsContainer tồn tại
        if (!questionsContainer) {
            console.error('questionsContainer not found!');
            return;
        }
        
        // Reset form nhưng giữ lại editingQuizId
        resetForm(true); // keepEditingMode = true
        
        // Set title
        const quizTitleInput = document.getElementById('quizTitle');
        if (quizTitleInput) {
            quizTitleInput.value = quiz.title || '';
        }
        
        // Set quiz time limit (lấy từ question đầu tiên hoặc default)
        const quizTimeLimitInput = document.getElementById('quizTimeLimit');
        if (quizTimeLimitInput && quiz.questions && quiz.questions.length > 0) {
            // Lấy timeLimit từ question đầu tiên (vì tất cả questions sẽ có cùng timeLimit)
            const firstQuestionTimeLimit = quiz.questions[0].timeLimit || DEFAULT_TIME_LIMIT;
            quizTimeLimitInput.value = firstQuestionTimeLimit;
        } else if (quizTimeLimitInput) {
            quizTimeLimitInput.value = DEFAULT_TIME_LIMIT;
        }
        
        // Đổi text button submit
        const submitBtn = quizForm ? quizForm.querySelector('button[type="submit"]') : null;
        if (submitBtn) {
            submitBtn.textContent = 'Cập nhật Quiz';
        }
        
        // Load questions
        if (quiz.questions && quiz.questions.length > 0) {
            quiz.questions.forEach((question, index) => {
                // Tạm thời tắt updateQuestionNumbers trong addQuestion để tránh update nhiều lần
                const shouldUpdate = false;
                
                // Tăng questionCount trước
                questionCount++;
                const currentQuestionIndex = questionCount;
                
                // Tạo question element
                const questionDiv = document.createElement('div');
                questionDiv.className = 'question-item';
                questionDiv.dataset.questionIndex = currentQuestionIndex;
                
                // Lưu questionId vào data attribute để gửi lên khi update
                if (question.questionId) {
                    questionDiv.dataset.questionId = question.questionId;
                }

                questionDiv.innerHTML = `
                    <div class="question-header">
                        <h3>Câu hỏi ${index + 1}</h3>
                        <button type="button" class="btn-remove-question" onclick="removeQuestion(${currentQuestionIndex})">Xóa</button>
                    </div>
                    <div class="form-group">
                        <label>Nội dung câu hỏi:</label>
                        <textarea name="questionText_${currentQuestionIndex}" required placeholder="Nhập nội dung câu hỏi...">${(question.questionText || '').replace(/</g, '&lt;').replace(/>/g, '&gt;')}</textarea>
                    </div>
                    <div class="answers-container" id="answers_${currentQuestionIndex}">
                        <!-- Đáp án sẽ được thêm ở đây -->
                    </div>
                    <button type="button" class="btn-add-answer" onclick="addAnswer(${currentQuestionIndex})">Thêm đáp án</button>
                `;

                questionsContainer.appendChild(questionDiv);
                
                // Load answers
                const answersContainer = questionDiv.querySelector('.answers-container');
                if (answersContainer) {
                    if (question.answers && question.answers.length > 0) {
                        question.answers.forEach((answer, ansIndex) => {
                            const answerDiv = document.createElement('div');
                            answerDiv.className = 'answer-item';
                            
                            // Lưu answerId vào data attribute để gửi lên khi update
                            if (answer.answerId) {
                                answerDiv.dataset.answerId = answer.answerId;
                            }
                            
                            const answerText = (answer.text || '').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
                            
                            answerDiv.innerHTML = `
                                <div class="answer-content">
                                    <input type="text" name="answerText_${currentQuestionIndex}_${ansIndex + 1}" 
                                           placeholder="Nhập đáp án ${ansIndex + 1}..." 
                                           value="${answerText}" required>
                                    <label class="checkbox-label">
                                        <input type="radio" name="correctAnswer_${currentQuestionIndex}" 
                                               value="${ansIndex + 1}" 
                                               ${answer.isCorrect ? 'checked' : ''} required>
                                        <span>Đáp án đúng</span>
                                    </label>
                                    <button type="button" class="btn-remove-answer" onclick="removeAnswer(this)">Xóa</button>
                                </div>
                            `;
                            answersContainer.appendChild(answerDiv);
                        });
                    } else {
                        // Nếu không có answers, thêm đáp án mặc định
                        for (let i = 1; i <= DEFAULT_ANSWERS_COUNT; i++) {
                            addAnswer(currentQuestionIndex);
                        }
                    }
                }
            });
            
            // Cập nhật lại số thứ tự sau khi load tất cả questions
            updateQuestionNumbers();
        } else {
            // Nếu không có questions, thêm một câu hỏi mặc định
            addQuestion();
        }
    }

    // Delete quiz
    window.deleteQuiz = async function(quizId) {
        if (!confirm('Bạn có chắc muốn xóa quiz này? Hành động này không thể hoàn tác!')) {
            return;
        }

        try {
            const csrfToken = getCsrfToken();
            const csrfHeader = getCsrfHeader();
            const headers = {
                'Content-Type': 'application/json'
            };
            
            if (csrfToken && csrfHeader) {
                headers[csrfHeader] = csrfToken;
            }

            const response = await fetch(`/api/quiz/${quizId}`, {
                method: 'DELETE',
                headers: headers,
                credentials: 'include'
            });

            const result = await response.json();
            
            if (response.ok && result.success) {
                alert('Xóa quiz thành công!');
                loadQuizzes(); // Tải lại danh sách
            } else {
                // Hiển thị thông báo lỗi từ server
                const errorMsg = result.message || result.error || 'Có lỗi xảy ra khi xóa quiz!';
                alert('Lỗi: ' + errorMsg);
            }
        } catch (error) {
            console.error('Error deleting quiz:', error);
            alert('Có lỗi xảy ra khi xóa quiz! Vui lòng thử lại sau.');
        }
    };

    // Tải quiz khi trang load (chỉ nếu có lessonId)
    // Note: Trong manage-lessons.html, lessonId sẽ được set khi quiz form được mở
    const initialLessonId = getLessonId();
    if (initialLessonId) {
        loadQuizzes();
    }
    
    // Cập nhật lessonId khi quiz form được mở (từ quiz-create.js hoặc create-lessons.js)
    // Listen for changes to quizLessonId input
    const quizLessonIdInput = document.getElementById('quizLessonId');
    if (quizLessonIdInput) {
        // Theo dõi thay đổi giá trị input
        quizLessonIdInput.addEventListener('input', function() {
            const newLessonId = getCurrentLessonId();
            if (newLessonId && newLessonId !== lessonId) {
                lessonId = newLessonId;
                // Tự động load quizzes khi lessonId thay đổi
                loadQuizzes();
            }
        });
        
        // Cũng theo dõi thay đổi qua attribute (khi được set từ code khác)
        const observer = new MutationObserver(function() {
            const newLessonId = getCurrentLessonId();
            if (newLessonId && newLessonId !== lessonId) {
                lessonId = newLessonId;
                loadQuizzes();
            }
        });
        observer.observe(quizLessonIdInput, { attributes: true, attributeFilter: ['value'] });
    }

    // ============ IMPORT QUIZ FROM EXCEL ============
    const importQuizBtn = document.getElementById('importQuizBtn');
    const importQuizModal = document.getElementById('importQuizModal');
    const closeImportModal = document.getElementById('closeImportModal');
    const cancelImportBtn = document.getElementById('cancelImportBtn');
    const importQuizForm = document.getElementById('importQuizForm');
    const importProgress = document.getElementById('importProgress');

    // Mở modal import
    if (importQuizBtn) {
        importQuizBtn.addEventListener('click', function() {
            importQuizModal.style.display = 'flex';
            importQuizForm.reset();
            importProgress.style.display = 'none';
        });
    }

    // Đóng modal import
    if (closeImportModal) {
        closeImportModal.addEventListener('click', closeImportModalFunc);
    }

    if (cancelImportBtn) {
        cancelImportBtn.addEventListener('click', closeImportModalFunc);
    }

    function closeImportModalFunc() {
        importQuizModal.style.display = 'none';
        importQuizForm.reset();
        importProgress.style.display = 'none';
    }

    // Click ngoài modal để đóng
    window.addEventListener('click', function(event) {
        if (event.target === importQuizModal) {
            closeImportModalFunc();
        }
    });

    // Submit form import
    if (importQuizForm) {
        importQuizForm.addEventListener('submit', async function(e) {
            e.preventDefault();

            const fileInput = document.getElementById('excelFile');
            const file = fileInput.files[0];

            if (!file) {
                alert('Vui lòng chọn file Excel!');
                return;
            }

            // Validate file extension
            if (!file.name.endsWith('.xlsx')) {
                alert('Vui lòng chọn file Excel có định dạng .xlsx');
                return;
            }

            // Hiển thị progress
            importProgress.style.display = 'block';
            const submitBtn = importQuizForm.querySelector('button[type="submit"]');
            submitBtn.disabled = true;

            // Lấy lessonId hiện tại (có thể thay đổi khi form quiz được mở)
            const currentLessonId = getCurrentLessonId();
            if (!currentLessonId) {
                alert('Vui lòng chọn lesson trước khi import quiz!');
                return;
            }

            // Chuẩn bị FormData
            const formData = new FormData();
            formData.append('file', file);
            formData.append('lessonId', currentLessonId);

            try {
                const csrfToken = getCsrfToken();
                const csrfHeader = getCsrfHeader();
                const headers = {};
                
                if (csrfToken && csrfHeader) {
                    headers[csrfHeader] = csrfToken;
                }

                const response = await fetch('/api/quiz/import', {
                    method: 'POST',
                    headers: headers,
                    credentials: 'include',
                    body: formData
                });

                const result = await response.json();

                // Ẩn progress
                importProgress.style.display = 'none';
                submitBtn.disabled = false;

                if (result.success) {
                    const count = result.data.count;
                    const quizIds = result.data.quizIds || [];
                    
                    if (quizIds.length > 0) {
                        // Lấy quizId đầu tiên để redirect về edit
                        const quizId = quizIds[0];
                        const courseId = getCourseId();
                        const lessonId = getCurrentLessonId();
                        
                        if (courseId && lessonId) {
                            // Redirect về trang edit quiz
                            alert(`Import thành công ${count} quiz! Đang chuyển đến trang chỉnh sửa quiz...`);
                            window.location.href = `/courses/${courseId}/lessons/${lessonId}/quiz/create?editQuizId=${quizId}`;
                        } else {
                            // Fallback: reload danh sách quiz nếu không lấy được courseId/lessonId
                            alert(`Import thành công ${count} quiz!`);
                            closeImportModalFunc();
                            loadQuizzes();
                        }
                    } else {
                        // Không có quizId (trường hợp đặc biệt)
                        alert(`Import thành công ${count} quiz!`);
                        closeImportModalFunc();
                        loadQuizzes();
                    }
                } else {
                    alert('Lỗi: ' + result.message);
                }
            } catch (error) {
                console.error('Error:', error);
                importProgress.style.display = 'none';
                submitBtn.disabled = false;
                alert('Có lỗi xảy ra khi import quiz! Vui lòng thử lại sau.');
            }
        });
    }

    // Kiểm tra editQuizId trong URL và tự động load quiz để edit
    const urlParams = new URLSearchParams(window.location.search);
    const editQuizId = urlParams.get('editQuizId');
    if (editQuizId && typeof window.editQuiz === 'function') {
        // Set editingQuizId ngay lập tức để quiz-create.js biết đang edit mode
        window.editingQuizId = parseInt(editQuizId);
        
        // Đợi một chút để đảm bảo DOM đã sẵn sàng và quiz-create.js đã khởi tạo
        setTimeout(() => {
            window.editQuiz(parseInt(editQuizId));
            // Xóa editQuizId khỏi URL để tránh reload lại
            urlParams.delete('editQuizId');
            const newUrl = window.location.pathname + (urlParams.toString() ? '?' + urlParams.toString() : '');
            window.history.replaceState({}, '', newUrl);
        }, 1000); // Tăng thời gian đợi để đảm bảo form và auto-save đã sẵn sàng
    }
});

