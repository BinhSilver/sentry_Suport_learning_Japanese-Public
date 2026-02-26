// Quiz View JavaScript - Cho phép student xem và làm quiz
document.addEventListener('DOMContentLoaded', function() {
    const quizForm = document.getElementById('quizForm');
    const quizFormContainer = document.getElementById('quizFormContainer');
    const quizResultContainer = document.getElementById('quizResultContainer');
    const loadingIndicator = document.getElementById('loadingIndicator');
    const cancelQuizBtn = document.getElementById('cancelQuizBtn');
    const questionsContainer = document.getElementById('questionsContainer');
    const resultContent = document.getElementById('resultContent');

    const quizId = window.quizId;
    const currentUserId = window.currentUserId;

    // Timer variables
    let quizTimer = null; // Global quiz timer
    let totalTimeRemaining = 0;

    // Load quiz từ API
    loadQuiz();

    // Timer functions
    function startQuizTimer(totalTime) {
        // Clear existing timer
        stopQuizTimer();

        totalTimeRemaining = totalTime;
        const timerElement = document.getElementById('quizTimerDisplay');
        if (!timerElement) return;

        quizTimer = setInterval(() => {
            totalTimeRemaining--;

            // Update display
            const minutes = Math.floor(totalTimeRemaining / 60);
            const seconds = totalTimeRemaining % 60;
            timerElement.textContent = `${minutes}:${seconds.toString().padStart(2, '0')}`;

            // Change color when time is running low
            if (totalTimeRemaining <= 60) { // Last minute
                timerElement.style.color = '#ef4444'; // Red
                timerElement.style.fontWeight = 'bold';
                timerElement.style.animation = 'pulse 1s infinite';
            } else if (totalTimeRemaining <= 300) { // Last 5 minutes
                timerElement.style.color = '#f59e0b'; // Orange
            } else {
                timerElement.style.color = '#10b981'; // Green
                timerElement.style.animation = 'none';
            }

            // Auto-submit when time runs out
            if (totalTimeRemaining <= 0) {
                clearInterval(quizTimer);
                quizTimer = null;

                // Auto-submit without confirmation
                // Lấy TẤT CẢ câu hỏi, kể cả câu chưa trả lời
                let answers = collectAnswers(true); // Bao gồm cả câu chưa trả lời

                // Đảm bảo tất cả câu hỏi đều được submit
                // Nếu câu chưa trả lời có userAnswerId = null, đổi thành -1 để backend xử lý
                answers = answers.map(answer => {
                    if (answer.userAnswerId === null || answer.userAnswerId === undefined) {
                        return {
                            questionId: answer.questionId,
                            userAnswerId: -1 // ID đặc biệt đại diện cho "chưa trả lời"
                        };
                    }
                    return answer;
                });

                // Nếu không có câu nào (trường hợp đặc biệt), tạo ít nhất 1 answer để tránh lỗi
                if (answers.length === 0) {
                    const firstQuestion = questionsContainer.querySelector('.question-item');
                    if (firstQuestion) {
                        const questionId = parseInt(firstQuestion.dataset.questionId);
                        answers = [{
                            questionId: questionId,
                            userAnswerId: -1 // ID đặc biệt đại diện cho "chưa trả lời"
                        }];
                    }
                }

                submitQuiz(answers, true); // isAutoSubmit = true
                return;
            }
        }, 1000);
    }

    function stopQuizTimer() {
        if (quizTimer) {
            clearInterval(quizTimer);
            quizTimer = null;
        }
    }

    function getTotalQuizTime(quiz) {
        if (!quiz.questions || quiz.questions.length === 0) return 0;

        // TimeLimit is now the TOTAL time for the entire quiz, not per question
        // All questions have the same timeLimit value (set at quiz level)
        // So we just take the timeLimit from the first question
        const firstQuestion = quiz.questions[0];
        return firstQuestion?.timeLimit || 300; // Default 300 seconds (5 minutes) if not set
    }

    // Hủy quiz
    if (cancelQuizBtn) {
        cancelQuizBtn.addEventListener('click', function() {
            if (confirm('Bạn có chắc muốn hủy? Các câu trả lời sẽ không được lưu.')) {
                stopQuizTimer(); // Stop timer before leaving
                window.history.back();
            }
        });
    }

    // Submit quiz
    if (quizForm) {
        quizForm.addEventListener('submit', async function(e) {
            e.preventDefault();

            if (!confirm('Bạn có chắc muốn nộp bài? Sau khi nộp, bạn không thể sửa lại.')) {
                return;
            }

            let answers = collectAnswers(true); // Bao gồm cả câu chưa trả lời

            // Kiểm tra xem có câu hỏi nào chưa trả lời không
            const totalQuestions = questionsContainer.querySelectorAll('.question-item').length;
            const answeredQuestions = answers.filter(a => a.userAnswerId !== null && a.userAnswerId !== undefined).length;

            if (answeredQuestions < totalQuestions) {
                if (!confirm(`Bạn đã trả lời ${answeredQuestions}/${totalQuestions} câu hỏi. Bạn có muốn nộp bài không?`)) {
                    return;
                }
            }

            // Đảm bảo tất cả câu hỏi đều được submit
            // Nếu câu chưa trả lời có userAnswerId = null, đổi thành -1 để backend xử lý
            answers = answers.map(answer => {
                if (answer.userAnswerId === null || answer.userAnswerId === undefined) {
                    return {
                        questionId: answer.questionId,
                        userAnswerId: -1 // ID đặc biệt đại diện cho "chưa trả lời"
                    };
                }
                return answer;
            });

            await submitQuiz(answers, false); // Manual submit
        });
    }

    // Load quiz từ API
    async function loadQuiz() {
        try {
            loadingIndicator.style.display = 'block';
            quizFormContainer.style.display = 'none';

            const response = await fetch(`/api/quiz/${quizId}`, {
                method: 'GET',
                credentials: 'include'
            });

            const data = await response.json();

            if (data.success && data.data) {
                displayQuiz(data.data);
                loadingIndicator.style.display = 'none';
                quizFormContainer.style.display = 'block';
            } else {
                loadingIndicator.innerHTML = '<p style="color: #ef4444;">Không thể tải quiz. ' + (data.message || '') + '</p>';
            }
        } catch (error) {
            console.error('Error loading quiz:', error);
            loadingIndicator.innerHTML = '<p style="color: #ef4444;">Có lỗi xảy ra khi tải quiz.</p>';
        }
    }

    // Hiển thị quiz
    function displayQuiz(quiz) {
        if (!quiz.questions || quiz.questions.length === 0) {
            questionsContainer.innerHTML = '<p class="no-questions">Quiz này chưa có câu hỏi nào.</p>';
            return;
        }

        questionsContainer.innerHTML = quiz.questions.map((question, index) => {
            // Lọc ra những đáp án có AnswerNumber (không null) để hiển thị
            const validAnswers = question.answers.filter(answer => answer.answerNumber != null);

            const answersHtml = validAnswers.map((answer, ansIndex) => `
                <div class="answer-option">
                    <input type="radio"
                           name="question_${question.questionId}"
                           id="answer_${question.questionId}_${answer.answerId}"
                           value="${answer.answerId}"
                           required>
                    <label for="answer_${question.questionId}_${answer.answerId}">
                        <span class="answer-number">${answer.answerNumber}</span>
                        <span class="answer-text">${answer.text || ''}</span>
                    </label>
                </div>
            `).join('');

            return `
                <div class="question-item" data-question-id="${question.questionId}">
                    <div class="question-header">
                        <h3>Câu ${index + 1}</h3>
                    </div>
                    <div class="question-text">${question.questionText || ''}</div>
                    <div class="answers-list">
                        ${answersHtml}
                    </div>
                </div>
            `;
        }).join('');

        // Start total quiz timer
        const totalQuizTime = getTotalQuizTime(quiz);
        if (totalQuizTime > 0) {
            startQuizTimer(totalQuizTime);
        }
    }

    // Thu thập câu trả lời từ form
    function collectAnswers(includeUnanswered = true) {
        const answers = [];
        const questionItems = questionsContainer.querySelectorAll('.question-item');

        questionItems.forEach(item => {
            const questionId = item.dataset.questionId;
            const selectedAnswer = item.querySelector(`input[name="question_${questionId}"]:checked`);

            if (selectedAnswer) {
                // Câu đã trả lời - đảm bảo userAnswerId là số nguyên hợp lệ
                const answerId = parseInt(selectedAnswer.value);
                if (!isNaN(answerId) && answerId > 0) {
                    answers.push({
                        questionId: parseInt(questionId),
                        userAnswerId: answerId
                    });
                }
            } else if (includeUnanswered) {
                // Câu chưa trả lời - chỉ thêm khi includeUnanswered = true
                answers.push({
                    questionId: parseInt(questionId),
                    userAnswerId: null // Hoặc có thể để null hoặc một giá trị đặc biệt
                });
            }
        });

        return answers;
    }

    // Submit quiz
    async function submitQuiz(answers, isAutoSubmit = false) {
        // Stop quiz timer
        stopQuizTimer();

        try {
            loadingIndicator.style.display = 'block';
            quizFormContainer.style.display = 'none';

            const requestData = {
                quizId: quizId,
                userId: currentUserId,
                answers: answers
            };

            const response = await fetch('/api/quiz/submit', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    [getCsrfHeader()]: getCsrfToken()
                },
                credentials: 'include',
                body: JSON.stringify(requestData)
            });

            const result = await response.json();

            if (result.success && result.data) {
                displayResult(result.data);
                loadingIndicator.style.display = 'none';
                quizResultContainer.style.display = 'block';
            } else {
                console.error('Submit failed:', result.message);
                if (!isAutoSubmit) {
                    alert('Lỗi: ' + (result.message || 'Không thể nộp bài'));
                    loadingIndicator.style.display = 'none';
                    quizFormContainer.style.display = 'block';
                } else {
                    // For auto-submit, try to show result anyway or show error message
                    loadingIndicator.innerHTML = '<p style="color: #ef4444;">Hết thời gian! Đang xử lý kết quả...</p>';
                    // Try to reload the page or show a message
                    setTimeout(() => {
                        alert('Hết thời gian làm bài! Có lỗi khi nộp bài tự động. Vui lòng liên hệ giáo viên.');
                        window.location.reload();
                    }, 2000);
                }
            }
        } catch (error) {
            console.error('Error submitting quiz:', error);
            if (!isAutoSubmit) {
                alert('Có lỗi xảy ra khi nộp bài!');
                loadingIndicator.style.display = 'none';
                quizFormContainer.style.display = 'block';
            } else {
                // For auto-submit, show message and reload
                loadingIndicator.innerHTML = '<p style="color: #ef4444;">Hết thời gian! Có lỗi kết nối...</p>';
                setTimeout(() => {
                    alert('Hết thời gian làm bài! Có lỗi khi nộp bài tự động. Đang tải lại trang...');
                    window.location.reload();
                }, 2000);
            }
        }
    }

    // Hiển thị kết quả
    function displayResult(result) {
        // Kiểm tra đạt yêu cầu (>= 70%)
        const isPassed = result.isPassed !== undefined ? result.isPassed : result.score >= 70.0;
        const scoreColor = isPassed ? '#10b981' : '#ef4444';
        const passStatusText = isPassed ? 'ĐẠT YÊU CẦU' : 'CHƯA ĐẠT';
        const passStatusMessage = isPassed 
            ? 'Chúc mừng! Bạn đã hoàn thành bài quiz.' 
            : 'Bạn cần đạt ít nhất 70% để hoàn thành bài quiz. Hãy cố gắng hơn!';
        const passStatusColor = isPassed ? '#10b981' : '#ef4444';

        resultContent.innerHTML = `
            <div class="result-summary">
                <div class="score-circle" style="border-color: ${scoreColor}">
                    <div class="score-value" style="color: ${scoreColor}">
                        ${result.score.toFixed(1)}%
                    </div>
                </div>
                <div class="pass-status" style="background-color: ${passStatusColor}20; border: 2px solid ${passStatusColor}; padding: 1rem; border-radius: 8px; margin: 1rem 0; text-align: center;">
                    <div style="font-size: 1.25rem; font-weight: bold; color: ${passStatusColor}; margin-bottom: 0.5rem;">
                        ${passStatusText}
                    </div>
                    <div style="color: #666; font-size: 0.9rem;">
                        ${passStatusMessage}
                    </div>
                    <div style="color: #666; font-size: 0.85rem; margin-top: 0.5rem;">
                        (Yêu cầu: ≥ 70% | Điểm của bạn: ${result.score.toFixed(1)}%)
                    </div>
                </div>
                <div class="result-stats">
                    <div class="stat-item">
                        <span class="stat-label">Tổng số câu:</span>
                        <span class="stat-value">${result.totalQuestions}</span>
                    </div>
                    <div class="stat-item">
                        <span class="stat-label">Số câu đúng:</span>
                        <span class="stat-value" style="color: #10b981">${result.correctAnswers}</span>
                    </div>
                    <div class="stat-item">
                        <span class="stat-label">Số câu sai:</span>
                        <span class="stat-value" style="color: #ef4444">${result.totalQuestions - result.correctAnswers}</span>
                    </div>
                    <div class="stat-item">
                        <span class="stat-label">Tỷ lệ đúng:</span>
                        <span class="stat-value" style="color: ${scoreColor}; font-weight: bold">${result.score.toFixed(1)}%</span>
                    </div>
                </div>
            </div>

            <div class="result-details">
                <h3>Chi tiết từng câu hỏi:</h3>
                ${result.questions.map((q, index) => `
                    <div class="result-question ${q.isCorrect ? 'correct' : 'incorrect'}">
                        <div class="result-question-header">
                            <h4>Câu ${index + 1}: ${q.questionText}</h4>
                            <span class="result-badge ${q.isCorrect ? 'badge-correct' : 'badge-incorrect'}">
                                ${q.isCorrect ? '✓ Đúng' : '✗ Sai'}
                            </span>
                        </div>
                        <div class="result-answer-details">
                            <div class="answer-detail">
                                <span class="answer-label">Câu trả lời của bạn:</span>
                                <span class="answer-value ${q.isCorrect ? 'answer-correct' : 'answer-incorrect'}">
                                    ${q.userAnswer || 'Chưa trả lời'}
                                </span>
                            </div>
                            <div class="answer-detail">
                                <span class="answer-label">Đáp án đúng:</span>
                                <span class="answer-value answer-correct">
                                    ${q.correctAnswer || 'Không có dữ liệu'}
                                </span>
                            </div>
                        </div>
                    </div>
                `).join('')}
            </div>
        `;
        
        // Add CTA buttons based on result
        const resultActions = document.getElementById('resultActions');
        if (resultActions) {
            const lessonId = window.lessonId || document.getElementById('lessonId')?.value;
            const courseId = window.courseId || document.getElementById('courseId')?.value;
            const lessonUrl = courseId && lessonId ? `/courses/${courseId}/lessons/${lessonId}/detail` : '#';
            
            let buttonsHTML = '';
            
            if (isPassed) {
                // Pass: Show "Continue to Next Lesson" button (will check access before navigating)
                buttonsHTML = `
                    <button type="button" id="continueToNextLessonBtn" class="btn-cta btn-cta-next">Tiếp tục bài học tiếp theo</button>
                    <a href="${lessonUrl}" class="btn-cta btn-cta-review">Xem lại bài học</a>
                `;
                
                // Show celebration animation
                showCelebration();
                
                // Show unlock notification
                setTimeout(() => {
                    showUnlockNotification(lessonId, courseId);
                }, 1000);
            } else {
                // Fail: Show "Retake Quiz" and "Review Lesson" buttons
                buttonsHTML = `
                    <button onclick="window.location.reload()" class="btn-cta btn-cta-retake">Làm lại quiz</button>
                    <a href="${lessonUrl}" class="btn-cta btn-cta-review">Xem lại bài học</a>
                `;
            }
            
            resultActions.innerHTML = buttonsHTML;
            
            // Handle Continue to Next Lesson button
            const continueBtn = document.getElementById('continueToNextLessonBtn');
            if (continueBtn && lessonId && courseId) {
                continueBtn.addEventListener('click', async function() {
                    try {
                        // Get next lesson ID from API
                        const response = await fetch(`/courses/${courseId}/lessons/${lessonId}/next`, {
                            method: 'GET',
                            headers: {
                                'Content-Type': 'application/json',
                                [getCsrfHeader()]: getCsrfToken()
                            },
                            credentials: 'include'
                        });
                        
                        if (response.ok) {
                            const data = await response.json();
                            if (data.success && data.data) {
                                // Check if next lesson has quiz
                                if (data.data.hasQuiz === false) {
                                    // Next lesson doesn't have quiz - show message
                                    showErrorInQuizResult('Hiện tại bạn đã học hết các bài học có sẵn. Bài học tiếp theo chưa có quiz nên chưa thể học được. Vui lòng quay lại trang khóa học.');
                                    return;
                                }
                                
                                if (data.data.canAccess && data.data.nextLessonId) {
                                    // Navigate to next lesson detail
                                    window.location.href = `/lessons/${data.data.nextLessonId}/detail`;
                                } else {
                                    // Cannot access next lesson - show error
                                    showErrorInQuizResult('Bạn cần hoàn thành và đạt ít nhất 70% trong quiz của bài học này để tiếp tục.');
                                }
                            } else if (data.data && !data.data.nextLessonId) {
                                // No next lesson
                                showErrorInQuizResult('Hiện tại bạn đã học hết các bài học có sẵn. Chưa có bài học tiếp theo.');
                            } else {
                                showErrorInQuizResult('Không thể tải thông tin bài học tiếp theo. Vui lòng thử lại.');
                            }
                        } else {
                            // API error - fallback: navigate to course detail
                            if (courseId) {
                                window.location.href = `/courses/detail/${courseId}`;
                            } else {
                                showErrorInQuizResult('Không thể tải thông tin bài học tiếp theo. Vui lòng thử lại.');
                            }
                        }
                    } catch (error) {
                        console.error('Error getting next lesson:', error);
                        // Fallback: navigate to course detail
                        if (courseId) {
                            window.location.href = `/courses/detail/${courseId}`;
                        } else {
                            showErrorInQuizResult('Có lỗi xảy ra. Vui lòng thử lại.');
                        }
                    }
                });
            }
        }
    }
    
    // Show error message in quiz result
    function showErrorInQuizResult(message) {
        const errorDiv = document.createElement('div');
        errorDiv.className = 'quiz-result-error';
        errorDiv.innerHTML = `
            <div class="error-message-box">
                <span class="error-icon">⚠️</span>
                <span class="error-text">${message}</span>
            </div>
        `;
        
        const resultActions = document.getElementById('resultActions');
        if (resultActions) {
            resultActions.insertBefore(errorDiv, resultActions.firstChild);
            
            // Scroll to error
            errorDiv.scrollIntoView({ behavior: 'smooth', block: 'center' });
            
            // Remove error after 5 seconds
            setTimeout(() => {
                errorDiv.remove();
            }, 5000);
        }
    }
    
    // Celebration animation when pass quiz
    function showCelebration() {
        const celebration = document.createElement('div');
        celebration.className = 'celebration-overlay';
        celebration.innerHTML = `
            <div class="celebration-content">
                <div class="celebration-icon">🎉</div>
                <div class="celebration-text">Chúc mừng! Bạn đã đạt yêu cầu!</div>
            </div>
        `;
        document.body.appendChild(celebration);
        
        setTimeout(() => {
            celebration.classList.add('show');
        }, 10);
        
        setTimeout(() => {
            celebration.classList.remove('show');
            setTimeout(() => {
                celebration.remove();
            }, 500);
        }, 3000);
    }
    
    // Show unlock notification
    function showUnlockNotification(lessonId, courseId) {
        const notification = document.createElement('div');
        notification.className = 'unlock-notification';
        notification.innerHTML = `
            <div class="notification-content">
                <span class="notification-icon">🎉</span>
                <span class="notification-text">Bài học tiếp theo đã được mở khóa!</span>
                <button class="notification-close" onclick="this.parentElement.parentElement.remove()">×</button>
            </div>
        `;
        document.body.appendChild(notification);
        
        setTimeout(() => {
            notification.classList.add('show');
        }, 10);
        
        // Auto dismiss after 5 seconds
        setTimeout(() => {
            notification.classList.remove('show');
            setTimeout(() => {
                notification.remove();
            }, 300);
        }, 5000);
        
        // Click to navigate to course detail
        notification.addEventListener('click', () => {
            if (courseId) {
                window.location.href = `/courses/detail/${courseId}`;
            }
        });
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
});

