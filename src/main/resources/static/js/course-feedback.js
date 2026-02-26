/**
 * Course Feedback Management
 * Handles all feedback-related functionality on course detail pages
 */

class CourseFeedback {
    constructor(courseId) {
        this.courseId = courseId;
        this.currentPage = 0;
        this.pageSize = 10;
        this.hasNextPage = true;
        this.isLoading = false;
        this.userFeedback = null; // Store user's existing feedback

        this.initializeElements();
        this.bindEvents();
        this.loadFeedbackSummary();
        this.loadFeedbackList();
        this.loadUserFeedback();
    }

    initializeElements() {
        // Summary elements
        this.summaryContainer = document.getElementById('feedback-summary');
        this.averageRating = document.getElementById('average-rating');
        this.ratingStars = document.getElementById('rating-stars');
        this.totalFeedback = document.getElementById('total-feedback');

        // Form elements
        this.formContainer = document.getElementById('feedback-form-container');
        this.feedbackForm = document.getElementById('feedback-form');
        this.toggleFormBtn = document.getElementById('toggle-feedback-form');
        this.submitBtn = document.getElementById('submit-feedback');
        this.cancelBtn = document.getElementById('cancel-feedback');
        this.charCount = document.getElementById('char-count');
        this.feedbackContent = document.getElementById('feedback-content');

        // List elements
        this.feedbackList = document.getElementById('feedback-list');
        this.loadingElement = document.getElementById('feedback-loading');
        this.loadMoreContainer = document.getElementById('load-more-container');
        this.loadMoreBtn = document.getElementById('load-more-feedback');
    }

    bindEvents() {
        // Form toggle
        if (this.toggleFormBtn) {
            this.toggleFormBtn.addEventListener('click', () => this.toggleFeedbackForm());
        }

        // Form submission
        if (this.feedbackForm) {
            this.feedbackForm.addEventListener('submit', (e) => this.submitFeedback(e));
        }

        // Cancel form
        if (this.cancelBtn) {
            this.cancelBtn.addEventListener('click', () => this.cancelFeedbackForm());
        }

        // Character count
        if (this.feedbackContent) {
            this.feedbackContent.addEventListener('input', () => this.updateCharCount());
        }

        // Load more
        if (this.loadMoreBtn) {
            this.loadMoreBtn.addEventListener('click', () => this.loadMoreFeedback());
        }

        // Star rating selection
        document.querySelectorAll('.star-label').forEach((star, index) => {
            star.addEventListener('click', (e) => {
                // Calculate rating based on position (left to right: first star = 1 star)
                const rating = index + 1;
                this.selectStarRating(rating);
            });
        });

        // Bind events for feedback actions (edit, delete, report)
        this.bindFeedbackActions();

        // Bind events for vote buttons
        this.bindVoteButtons();
    }

    bindFeedbackActions() {
        // Use event delegation for feedback actions
        document.addEventListener('click', (e) => {
            const target = e.target.closest('[data-action]');
            if (!target) return;

            e.preventDefault();
            const feedbackId = parseInt(target.getAttribute('data-feedback-id'));
            const action = target.getAttribute('data-action');

            if (action === 'edit') {
                this.editFeedback(feedbackId);
            } else if (action === 'delete') {
                this.deleteFeedback(feedbackId);
            } else if (action === 'report') {
                this.reportFeedback(feedbackId);
            }
        });
    }

    bindVoteButtons() {
        // Use event delegation for vote buttons
        document.addEventListener('click', (e) => {
            const target = e.target.closest('[data-vote-type]');
            if (!target) return;

            e.preventDefault();
            const feedbackId = parseInt(target.getAttribute('data-feedback-id'));
            const voteType = parseInt(target.getAttribute('data-vote-type'));

            this.voteOnFeedback(feedbackId, voteType);
        });
    }

    async loadFeedbackSummary() {
        try {
            const response = await fetch(`/api/feedback/course/${this.courseId}/summary`, {
                credentials: 'same-origin'
            });
            const result = await response.json();

            if (result.success) {
                this.updateFeedbackSummary(result.data);
            }
        } catch (error) {
            console.error('Error loading feedback summary:', error);
        }
    }

    async loadFeedbackList(loadMore = false) {
        if (this.isLoading || (!loadMore && !this.hasNextPage)) return;

        this.isLoading = true;
        this.showLoading(true);

        try {
            const page = loadMore ? this.currentPage + 1 : 0;
            const response = await fetch(`/api/feedback/course/${this.courseId}?page=${page}&size=${this.pageSize}`, {
                credentials: 'same-origin'
            });
            const result = await response.json();

            if (result.success) {
                if (!loadMore) {
                    this.feedbackList.innerHTML = '';
                }

                this.renderFeedbackList(result.data.feedbacks, loadMore);
                this.currentPage = result.data.currentPage;
                this.hasNextPage = result.data.hasNext;

                this.updateLoadMoreButton();
            }
        } catch (error) {
            console.error('Error loading feedback list:', error);
            this.showError('Failed to load reviews. Please try again.');
        } finally {
            this.isLoading = false;
            this.showLoading(false);
        }
    }

    async loadMoreFeedback() {
        await this.loadFeedbackList(true);
    }

    async loadUserFeedback() {
        try {
            const response = await fetch(`/api/feedback/course/${this.courseId}/my-feedback`, {
                credentials: 'same-origin'
            });

            if (response.ok) {
                const result = await response.json();
                if (result.success && result.data) {
                    this.userFeedback = result.data;
                    this.updateUIForExistingFeedback();
                }
            }
        } catch (error) {
            console.error('Error loading user feedback:', error);
        }
    }

    updateUIForExistingFeedback() {
        if (!this.userFeedback) return;

        // Update button text
        if (this.toggleFormBtn) {
            this.toggleFormBtn.textContent = 'Chỉnh sửa đánh giá';
        }

        // Update header text
        const header = document.querySelector('.feedback-form-header h3');
        if (header) {
            header.textContent = 'Chỉnh sửa đánh giá';
        }
    }

    async submitFeedback(event) {
        event.preventDefault();

        const formData = new FormData(this.feedbackForm);
        const rating = formData.get('rating');
        const content = formData.get('content');

        if (!rating) {
            this.showError('Please select a rating');
            return;
        }

        this.setSubmitButtonLoading(true);

        try {
            // Use PUT endpoint if user has existing feedback, POST for new feedback
            const url = this.userFeedback ? `/api/feedback/${this.userFeedback.feedbackId}` : '/api/feedback';
            const method = this.userFeedback ? 'PUT' : 'POST';

            const response = await fetch(url, {
                method: method,
                headers: {
                    'Content-Type': 'application/json',
                },
                credentials: 'same-origin', // Include cookies
                body: JSON.stringify({
                    courseId: this.courseId,
                    rating: parseInt(rating),
                    content: content
                })
            });

            if (!response.ok) {
                const errorText = await response.text();
                console.error('Response error:', errorText);
                throw new Error(`HTTP ${response.status}: ${errorText}`);
            }

            const result = await response.json();
            console.log('Response data:', result);

            if (result.success) {
                const isUpdate = this.userFeedback !== null;
                this.showSuccess(isUpdate ? 'Review updated successfully!' : 'Review submitted successfully!');
                this.cancelFeedbackForm();

                // Update user feedback reference
                this.userFeedback = result.data;

                // Update existing feedback in list or add new one
                if (isUpdate) {
                    this.updateFeedbackItem(result.data);
                } else {
                // Add new feedback to the top of the list immediately
                const feedbackElement = this.createFeedbackElement(result.data);

                if (this.feedbackList.children.length > 0) {
                    this.feedbackList.insertBefore(feedbackElement, this.feedbackList.firstChild);
                } else {
                    this.feedbackList.appendChild(feedbackElement);
                }

                // Remove empty state if it exists
                const emptyState = this.feedbackList.querySelector('.empty-feedback');
                if (emptyState) {
                    emptyState.remove();
                }
                }

                // Reload summary only
                this.loadFeedbackSummary();

                // Update UI to reflect that user now has feedback
                this.updateUIForExistingFeedback();
            } else {
                this.showError(result.message);
            }
        } catch (error) {
            console.error('Error submitting feedback:', error);
            this.showError('Failed to submit review. Please try again.');
        } finally {
            this.setSubmitButtonLoading(false);
        }
    }

    async voteOnFeedback(feedbackId, voteType) {
        try {
            const response = await fetch(`/api/feedback/${feedbackId}/vote`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                },
                credentials: 'same-origin',
                body: JSON.stringify({ voteType: voteType })
            });

            const result = await response.json();

            if (result.success) {
                this.updateFeedbackItem(result.data);
            } else {
                this.showError(result.message);
            }
        } catch (error) {
            console.error('Error voting on feedback:', error);
            this.showError('Failed to vote. Please try again.');
        }
    }

    async deleteFeedback(feedbackId) {
        if (!confirm('Are you sure you want to delete this review?')) return;

        try {
            const response = await fetch(`/api/feedback/${feedbackId}`, {
                method: 'DELETE'
            });

            const result = await response.json();

            if (result.success) {
                this.showSuccess('Review deleted successfully!');
                this.loadFeedbackSummary();
                this.currentPage = 0;
                this.loadFeedbackList();
            } else {
                this.showError(result.message);
            }
        } catch (error) {
            console.error('Error deleting feedback:', error);
            this.showError('Failed to delete review. Please try again.');
        }
    }

    async reportFeedback(feedbackId) {
        if (!confirm('Are you sure you want to report this review as inappropriate?')) return;

        try {
            const response = await fetch(`/api/feedback/${feedbackId}/report`, {
                method: 'POST'
            });

            const result = await response.json();

            if (result.success) {
                this.showSuccess('Review reported successfully!');
            } else {
                this.showError(result.message);
            }
        } catch (error) {
            console.error('Error reporting feedback:', error);
            this.showError('Failed to report review. Please try again.');
        }
    }

    updateFeedbackSummary(summary) {
        // Update average rating
        this.averageRating.textContent = summary.averageRating.toFixed(1);

        // Update stars
        const stars = this.ratingStars.querySelectorAll('.star');
        const rating = Math.round(summary.averageRating);
        stars.forEach((star, index) => {
            star.classList.toggle('active', index < rating);
        });

        // Update rating bars
        summary.ratingDistribution.forEach((count, index) => {
            const ratingValue = index + 1;
            const barFill = document.getElementById(`rating-bar-${ratingValue}`);
            const countElement = document.getElementById(`rating-count-${ratingValue}`);

            if (barFill && countElement) {
                const percentage = summary.totalFeedbacks > 0 ? (count / summary.totalFeedbacks) * 100 : 0;
                barFill.style.width = `${percentage}%`;
                countElement.textContent = count;
            }
        });

        // Update total feedback count
        this.totalFeedback.textContent = summary.totalFeedbacks;
    }

    renderFeedbackList(feedbacks, append = false) {
        if (!append) {
            this.feedbackList.innerHTML = '';
        }

        feedbacks.forEach(feedback => {
            const feedbackElement = this.createFeedbackElement(feedback);
            this.feedbackList.appendChild(feedbackElement);
        });

        if (feedbacks.length === 0 && !append) {
            this.showEmptyState();
        }
    }

    createFeedbackElement(feedback) {
        const feedbackDiv = document.createElement('div');
        feedbackDiv.className = 'feedback-item';
        feedbackDiv.setAttribute('data-feedback-id', feedback.feedbackId);

        feedbackDiv.innerHTML = `
            <div class="feedback-header">
                <div class="user-info">
                    <div class="user-avatar">
                        ${feedback.userAvatar ?
                            `<img src="${feedback.userAvatar}" alt="${feedback.userName}">` :
                            `<div class="avatar-placeholder">${feedback.userName.charAt(0).toUpperCase()}</div>`
                        }
                    </div>
                    <div class="user-details">
                        <div class="user-name">${feedback.userName}</div>
                        <div class="rating-stars">
                            ${this.createStarRating(feedback.rating)}
                        </div>
                    </div>
                </div>
                ${feedback.isOwner ? `
                    <div class="feedback-actions">
                        <button class="btn-action edit-feedback" data-feedback-id="${feedback.feedbackId}" data-action="edit">
                            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                                <path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"></path>
                                <path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"></path>
                            </svg>
                        </button>
                        <button class="btn-action delete-feedback" data-feedback-id="${feedback.feedbackId}" data-action="delete">
                            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                                <polyline points="3 6 5 6 21 6"></polyline>
                                <path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"></path>
                            </svg>
                        </button>
                    </div>
                ` : `
                    <div class="feedback-actions">
                        <button class="btn-action report-feedback" data-feedback-id="${feedback.feedbackId}" data-action="report">
                            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                                <path d="M4 4h16v16H4z"></path>
                                <path d="M9 9l6 6"></path>
                                <path d="M15 9l-6 6"></path>
                            </svg>
                        </button>
                    </div>
                `}
            </div>
            ${feedback.content ? `
                <div class="feedback-content">
                    ${feedback.content.replace(/\n/g, '<br>')}
                </div>
            ` : ''}
            <div class="feedback-footer">
                <div class="vote-actions">
                    <button class="vote-btn like-btn ${feedback.userVote === 1 ? 'active' : ''}"
                            data-feedback-id="${feedback.feedbackId}" data-vote-type="1">
                        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                            <path d="M14 9V5a3 3 0 0 0-3-3l-4 9v11h11.28a2 2 0 0 0 2-1.7l1.38-9a2 2 0 0 0-2-2.3zM7 22H4a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2h3"></path>
                        </svg>
                        <span class="vote-count">${feedback.likeCount}</span>
                    </button>
                    <button class="vote-btn dislike-btn ${feedback.userVote === -1 ? 'active' : ''}"
                            data-feedback-id="${feedback.feedbackId}" data-vote-type="-1">
                        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                            <path d="M10 15v4a3 3 0 0 0 3 3l4-9V2H5.72a2 2 0 0 0-2 1.7l-1.38 9a2 2 0 0 0 2 2.3zm7-13h2.67A2.31 2.31 0 0 1 22 4v7a2.31 2.31 0 0 1-2.33 2H17"></path>
                        </svg>
                        <span class="vote-count">${feedback.dislikeCount}</span>
                    </button>
                </div>
            </div>
        `;

        return feedbackDiv;
    }

    createStarRating(rating) {
        let stars = '';
        for (let i = 1; i <= 5; i++) {
            stars += `<span class="star ${i <= rating ? 'active' : ''}">★</span>`;
        }
        return stars;
    }

    updateFeedbackItem(feedback) {
        const existingElement = document.querySelector(`[data-feedback-id="${feedback.feedbackId}"]`);
        if (existingElement) {
            const newElement = this.createFeedbackElement(feedback);
            existingElement.replaceWith(newElement);
            // Events are handled by event delegation, no need to re-bind
        }
    }


    showEmptyState() {
        this.feedbackList.innerHTML = `
            <div class="empty-feedback">
                <div class="empty-icon">💬</div>
                <h3>No reviews yet</h3>
                <p>Be the first to share your thoughts about this course!</p>
            </div>
        `;
    }

    toggleFeedbackForm() {
        const isVisible = this.feedbackForm.style.display !== 'none';

        if (!isVisible) {
            // Opening form - populate with existing feedback if available
            if (this.userFeedback) {
                this.feedbackContent.value = this.userFeedback.content || '';
                this.selectStarRating(this.userFeedback.rating);
                this.updateCharCount();
            }
        }

        this.feedbackForm.style.display = isVisible ? 'none' : 'block';
        const buttonText = isVisible ? (this.userFeedback ? 'Chỉnh sửa đánh giá' : 'Write Review') : 'Cancel';
        this.toggleFormBtn.textContent = buttonText;
    }

    cancelFeedbackForm() {
        this.feedbackForm.style.display = 'none';
        this.feedbackForm.reset();
        this.selectStarRating(0);
        this.updateCharCount();

        // Update button text based on whether user has existing feedback
        if (this.userFeedback) {
            this.toggleFormBtn.textContent = 'Chỉnh sửa đánh giá';
            const header = document.querySelector('.feedback-form-header h3');
            if (header) {
                header.textContent = 'Chỉnh sửa đánh giá';
            }
        } else {
        this.toggleFormBtn.textContent = 'Write Review';
            const header = document.querySelector('.feedback-form-header h3');
            if (header) {
                header.textContent = 'Write a Review';
            }
        }
    }

    selectStarRating(rating) {
        // Clear all selected first
        document.querySelectorAll('.star-label').forEach(label => {
            label.classList.remove('selected');
        });

        // Apply selected to first 'rating' stars
        document.querySelectorAll('.star-label').forEach((label, index) => {
            if (index < rating) {  // Show first 'rating' stars as selected
                label.classList.add('selected');
            }
        });

        // Set the radio button
        const radioBtn = document.getElementById(`star${rating}`);
        if (radioBtn) radioBtn.checked = true;
    }

    updateCharCount() {
        const count = this.feedbackContent.value.length;
        this.charCount.textContent = count;
        this.charCount.classList.toggle('over-limit', count > 1000);
    }

    updateLoadMoreButton() {
        this.loadMoreContainer.style.display = this.hasNextPage ? 'block' : 'none';
    }

    showLoading(show) {
        this.loadingElement.style.display = show ? 'flex' : 'none';
    }

    setSubmitButtonLoading(loading) {
        this.submitBtn.disabled = loading;
        this.submitBtn.textContent = loading ? 'Submitting...' : 'Submit Review';
    }

    showSuccess(message) {
        this.showMessage(message, 'success');
    }

    showError(message) {
        this.showMessage(message, 'error');
    }

    showMessage(message, type) {
        // Create message element
        const messageEl = document.createElement('div');
        messageEl.className = `message message-${type}`;
        messageEl.textContent = message;

        // Add to page
        document.body.appendChild(messageEl);

        // Auto remove after 3 seconds
        setTimeout(() => {
            messageEl.remove();
        }, 3000);
    }

    async editFeedback(feedbackId) {
        try {
            const response = await fetch(`/api/feedback/${feedbackId}/edit`, {
                credentials: 'same-origin'
            });

            if (!response.ok) {
                if (response.status === 404) {
                    this.showError('Feedback not found');
                    return;
                }
                throw new Error(`HTTP ${response.status}`);
            }

            const result = await response.json();

            if (result.success) {
                this.showEditModal(result.data);
            } else {
                this.showError(result.message);
            }
        } catch (error) {
            console.error('Error loading feedback for editing:', error);
            this.showError('Failed to load feedback for editing');
        }
    }

    showEditModal(feedback) {
        // Create edit modal
        const modal = document.createElement('div');
        modal.className = 'edit-feedback-modal';
        modal.innerHTML = `
            <div class="edit-modal-overlay">
                <div class="edit-modal-content">
                    <div class="edit-modal-header">
                        <h3>Edit Your Review</h3>
                        <button class="close-modal-btn">&times;</button>
                    </div>
                    <form class="edit-feedback-form">
                        <div class="rating-input">
                            <label>Your Rating:</label>
                            <div class="star-rating">
                                <input type="radio" id="edit-star1" name="edit-rating" value="1" ${feedback.rating === 1 ? 'checked' : ''}>
                                <label for="edit-star1" class="star-label">★</label>
                                <input type="radio" id="edit-star2" name="edit-rating" value="2" ${feedback.rating === 2 ? 'checked' : ''}>
                                <label for="edit-star2" class="star-label">★</label>
                                <input type="radio" id="edit-star3" name="edit-rating" value="3" ${feedback.rating === 3 ? 'checked' : ''}>
                                <label for="edit-star3" class="star-label">★</label>
                                <input type="radio" id="edit-star4" name="edit-rating" value="4" ${feedback.rating === 4 ? 'checked' : ''}>
                                <label for="edit-star4" class="star-label">★</label>
                                <input type="radio" id="edit-star5" name="edit-rating" value="5" ${feedback.rating === 5 ? 'checked' : ''}>
                                <label for="edit-star5" class="star-label">★</label>
                            </div>
                        </div>

                        <div class="comment-input">
                            <label for="edit-feedback-content">Your Comment:</label>
                            <textarea id="edit-feedback-content" name="content" rows="4" maxlength="1000">${feedback.content || ''}</textarea>
                            <div class="char-count">
                                <span id="edit-char-count">${(feedback.content || '').length}</span>/1000
                            </div>
                        </div>

                        <div class="form-actions">
                            <button type="submit" class="btn btn-primary">Update Review</button>
                            <button type="button" class="btn btn-secondary cancel-edit-btn">Cancel</button>
                        </div>
                    </form>
                </div>
            </div>
        `;

        document.body.appendChild(modal);

        // Bind events
        this.bindEditModalEvents(modal, feedback.feedbackId);

        // Update star display
        this.updateEditStarDisplay(modal);
    }

    bindEditModalEvents(modal, feedbackId) {
        // Close modal
        const closeBtn = modal.querySelector('.close-modal-btn');
        const cancelBtn = modal.querySelector('.cancel-edit-btn');
        const overlay = modal.querySelector('.edit-modal-overlay');

        const closeModal = () => modal.remove();

        closeBtn.addEventListener('click', closeModal);
        cancelBtn.addEventListener('click', closeModal);
        overlay.addEventListener('click', (e) => {
            if (e.target === overlay) closeModal();
        });

        // Star rating
        modal.querySelectorAll('.star-label').forEach((star, index) => {
            star.addEventListener('click', () => {
                // Set radio button based on star position (left to right)
                const rating = index + 1; // First star = 1, last star = 5
                const radioBtn = modal.querySelector(`input[name="edit-rating"][value="${rating}"]`);
                if (radioBtn) {
                    radioBtn.checked = true;
                }
                this.updateEditStarDisplay(modal);
            });
        });

        // Character count
        const textarea = modal.querySelector('#edit-feedback-content');
        const charCount = modal.querySelector('#edit-char-count');

        textarea.addEventListener('input', () => {
            charCount.textContent = textarea.value.length;
            charCount.parentElement.classList.toggle('over-limit', textarea.value.length > 1000);
        });

        // Form submission
        const form = modal.querySelector('.edit-feedback-form');
        form.addEventListener('submit', async (e) => {
            e.preventDefault();
            await this.submitEditFeedback(feedbackId, form, modal);
        });
    }

    updateEditStarDisplay(modal) {
        const checkedRadio = modal.querySelector('input[name="edit-rating"]:checked');
        const rating = checkedRadio ? parseInt(checkedRadio.value) : 0;

        // Clear all selected first
        modal.querySelectorAll('.star-label').forEach(label => {
            label.classList.remove('selected');
        });

        // Apply selected to first 'rating' stars
        modal.querySelectorAll('.star-label').forEach((label, index) => {
            if (index < rating) {  // index 0,1,2,... show as selected for rating
                label.classList.add('selected');
            }
        });
    }

    async submitEditFeedback(feedbackId, form, modal) {
        const formData = new FormData(form);
        const rating = formData.get('edit-rating');
        const content = formData.get('content');

        if (!rating) {
            this.showError('Please select a rating');
            return;
        }

        const submitBtn = modal.querySelector('button[type="submit"]');
        submitBtn.disabled = true;
        submitBtn.textContent = 'Updating...';

        try {
            const response = await fetch(`/api/feedback/${feedbackId}`, {
                method: 'PUT',
                headers: {
                    'Content-Type': 'application/json',
                },
                credentials: 'same-origin',
                body: JSON.stringify({
                    courseId: this.courseId,
                    rating: parseInt(rating),
                    content: content
                })
            });

            const result = await response.json();

            if (result.success) {
                this.showSuccess('Review updated successfully!');
                modal.remove();
                // Update the feedback item in the list
                this.updateFeedbackItem(result.data);
                // Reload summary to reflect rating changes
                this.loadFeedbackSummary();
            } else {
                this.showError(result.message);
            }
        } catch (error) {
            console.error('Error updating feedback:', error);
            this.showError('Failed to update review. Please try again.');
        } finally {
            submitBtn.disabled = false;
            submitBtn.textContent = 'Update Review';
        }
    }
}

// Initialize when DOM is loaded
document.addEventListener('DOMContentLoaded', function() {
    // Get course ID from URL
    const urlPath = window.location.pathname;
    const courseIdMatch = urlPath.match(/\/courses\/detail\/(\d+)/);
    if (courseIdMatch) {
        const courseId = courseIdMatch[1];
        window.courseFeedback = new CourseFeedback(courseId);
    }
});
