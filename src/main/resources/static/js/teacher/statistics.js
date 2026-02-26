/**
 * Teacher Statistics Page
 * Handles course selection and statistics display
 */

document.addEventListener('DOMContentLoaded', function() {
    const courseSelect = document.getElementById('courseSelect');
    const loadingState = document.getElementById('loadingState');
    const emptyState = document.getElementById('emptyState');
    const statsContent = document.getElementById('statsContent');

    courseSelect.addEventListener('change', async function() {
        const courseId = this.value;
        const courseInfo = document.getElementById('courseInfo');
        const selectedOption = this.options[this.selectedIndex];

        if (!courseId) {
            loadingState.style.display = 'none';
            statsContent.style.display = 'none';
            emptyState.style.display = 'block';
            courseInfo.style.display = 'none';
            return;
        }

        // Show course info
        const courseText = selectedOption.text;
        const lessonMatch = courseText.match(/\((\d+)\s+bài học\)/);
        if (lessonMatch) {
            document.getElementById('courseLessons').textContent = lessonMatch[1] + ' bài học';
        }
        courseInfo.style.display = 'block';

        // Show loading
        emptyState.style.display = 'none';
        statsContent.style.display = 'none';
        loadingState.style.display = 'block';

        try {
            const response = await fetch(`/teacher/course/${courseId}/stats`);
            
            if (!response.ok) {
                throw new Error('Failed to load statistics');
            }

            const data = await response.json();

            // Update stats
            document.getElementById('totalEnrollments').textContent = data.totalEnrollments || 0;
            document.getElementById('totalLessons').textContent = data.totalLessons || 0;
            document.getElementById('totalQuizzes').textContent = data.totalQuizzes || 0;

            // Show stats
            loadingState.style.display = 'none';
            statsContent.style.display = 'block';

            // Animate numbers
            animateValue('totalEnrollments', 0, data.totalEnrollments || 0, 800);
            animateValue('totalLessons', 0, data.totalLessons || 0, 800);
            animateValue('totalQuizzes', 0, data.totalQuizzes || 0, 800);

        } catch (error) {
            console.error('Error loading statistics:', error);
            loadingState.style.display = 'none';
            emptyState.style.display = 'block';
            courseInfo.style.display = 'none';
            alert('Không thể tải thống kê. Vui lòng thử lại.');
        }
    });

    /**
     * Animate number counting effect
     * @param {string} id - Element ID
     * @param {number} start - Start value
     * @param {number} end - End value
     * @param {number} duration - Animation duration in ms
     */
    function animateValue(id, start, end, duration) {
        const element = document.getElementById(id);
        const range = end - start;
        const increment = range / (duration / 16);
        let current = start;

        const timer = setInterval(() => {
            current += increment;
            if ((increment > 0 && current >= end) || (increment < 0 && current <= end)) {
                current = end;
                clearInterval(timer);
            }
            element.textContent = Math.floor(current);
        }, 16);
    }
});
