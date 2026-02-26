/**
 * static/js/quiz-modal.js
 * Quiz Modal Management
 */

function openQuizModal(lessonId) {
    const modal = document.getElementById('quizModal');
    if (!modal) return;

    modal.style.display = 'flex';

    const input = document.getElementById('quizTitleInput');
    input.value = '';

    modal.dataset.lessonId = lessonId;
}

function closeQuizModal() {
    const modal = document.getElementById('quizModal');
    if (!modal) return;

    modal.style.display = 'none';
}

async function submitQuiz() {
    const input = document.getElementById('quizTitleInput');
    const title = input.value.trim();
    if (!title) {
        alert('Quiz title is required');
        return;
    }

    const modal = document.getElementById('quizModal');
    const lessonId = modal.dataset.lessonId;

    const main = document.querySelector('main[data-course-id]');
    const courseId = main.dataset.courseId;

    const result = await createQuizAjax(title, courseId, lessonId);

    if (result.success) {
        alert('✅ Quiz created successfully!');
        closeQuizModal();
// Optionally, update UI to indicate quiz exists, e.g., hide the create button for this lesson
    } else {
        alert('❌ Error: ' + result.message);
    }
}