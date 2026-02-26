/**
 * Course Search Functionality
 * Handles search input, results display, and pagination for courses
 */

class CourseSearch {
    constructor(options = {}) {
        this.searchUrl = options.searchUrl || '/courses/searchCourse';
        this.detailUrlTemplate = options.detailUrlTemplate || '/courseDetail?id=__ID__';
        this.resultsPerPage = options.resultsPerPage || 3;
        this.i18n = options.i18n || {
            viewDetails: 'Xem chi tiết',
            noResults: 'Không tìm thấy khóa học nào.'
        };

        this.$searchResults = $('#searchResults');
        this.$searchInput = $('#searchCourseInput');
        this.allResults = [];
        this.currentPage = 1;

        this.init();
    }

    init() {
        this.bindEvents();
    }

    bindEvents() {
        // Input event for search
        this.$searchInput.on('input', (e) => {
            this.handleSearchInput(e);
        });

        // Focus event to show results if available
        this.$searchInput.on('focus', () => {
            if (this.allResults.length > 0 && this.$searchInput.val().trim()) {
                this.renderResults();
            }
        });

        // Click outside to hide results
        $(document).on('click', (e) => {
            if (!$(e.target).closest('.search-container').length) {
                this.$searchResults.removeClass('show');
            }
        });
    }

    handleSearchInput(e) {
        const query = $(e.target).val().trim();

        if (!query) {
            this.$searchResults.removeClass('show').empty();
            this.allResults = [];
            return;
        }

        $.get(this.searchUrl, { query: query }, (data) => {
            this.allResults = Array.isArray(data) ? data : [];
            this.currentPage = 1;
            this.renderResults();
        }).fail(() => {
            this.$searchResults.html(`<div class="p-4 text-red-400">Lỗi tìm kiếm</div>`).addClass('show');
        });
    }

    renderResults() {
        this.$searchResults.empty();

        if (this.allResults.length === 0) {
            this.$searchResults.append(
                `<div class="p-4 text-center text-slate-400">${this.i18n.noResults}</div>`
            ).addClass('show');
            return;
        }

        const totalPages = Math.ceil(this.allResults.length / this.resultsPerPage);
        const start = (this.currentPage - 1) * this.resultsPerPage;
        const end = start + this.resultsPerPage;
        const pageResults = this.allResults.slice(start, end);

        const $ul = $('<ul>').addClass('list-group results-list');

        $.each(pageResults, (index, course) => {
            const title = course.title || 'Không có tiêu đề';
            const desc = course.description || 'Không có mô tả';
            const id = course.courseID || '';
            const url = this.detailUrlTemplate.replace('__ID__', id);

            const $li = $('<li>').addClass('list-group-item')
                .append($('<h5>').text(title))
                .append($('<p>').text(desc))
                .append($('<a>')
                    .addClass('btn btn-sm btn-wasabii')
                    .attr('href', url)
                    .text(this.i18n.viewDetails));

            $ul.append($li);
        });

        this.$searchResults.append($ul);

        // Pagination
        if (totalPages > 1) {
            const $pagination = $('<div>').addClass('pagination');

            // Previous button
            $('<button>').text('‹')
                .prop('disabled', this.currentPage === 1)
                .on('click', () => {
                    this.currentPage--;
                    this.renderResults();
                })
                .appendTo($pagination);

            // Page numbers
            for (let i = 1; i <= totalPages; i++) {
                $('<button>')
                    .text(i)
                    .toggleClass('active', i === this.currentPage)
                    .on('click', () => {
                        this.currentPage = i;
                        this.renderResults();
                    })
                    .appendTo($pagination);
            }

            // Next button
            $('<button>').text('›')
                .prop('disabled', this.currentPage === totalPages)
                .on('click', () => {
                    this.currentPage++;
                    this.renderResults();
                })
                .appendTo($pagination);

            this.$searchResults.append($pagination);
        }

        this.$searchResults.addClass('show');
    }

    // Public method to update options
    updateOptions(options) {
        Object.assign(this, options);
    }
}

// Auto-initialize when DOM is ready
$(document).ready(function () {
    // Function to check and initialize search
    const initializeSearch = () => {
        if ($('#searchResults').length && $('#searchCourseInput').length) {
            window.courseSearch = new CourseSearch({
                searchUrl: /*[[@{/courses/searchCourse}]]*/ '/courses/searchCourse',
                detailUrlTemplate: /*[[@{/courses/detail/}]]*/ '/courses/detail/' + '__ID__',
                i18n: typeof i18n !== 'undefined' ? i18n : {
                    viewDetails: 'Xem chi tiết',
                    noResults: 'Không tìm thấy khóa học nào.'
                }
            });
            return true;
        }
        return false;
    };

    // Try to initialize immediately
    if (!initializeSearch()) {
        // Use MutationObserver to watch for dynamically added elements
        const observer = new MutationObserver((mutations) => {
            mutations.forEach((mutation) => {
                if (mutation.type === 'childList') {
                    mutation.addedNodes.forEach((node) => {
                        if (node.nodeType === Node.ELEMENT_NODE) {
                            // Check if the added element contains our search elements
                            const hasSearchElements = $(node).find('#searchResults, #searchCourseInput').length > 0 ||
                                                     $(node).is('#searchResults, #searchCourseInput');

                            if (hasSearchElements) {
                                observer.disconnect();
                                setTimeout(() => initializeSearch(), 100);
                            }
                        }
                    });
                }
            });
        });

        // Start observing
        observer.observe(document.body, {
            childList: true,
            subtree: true
        });

        // Fallback: try multiple times with increasing delays
        let attempts = 0;
        const maxAttempts = 10;
        const tryInit = () => {
            attempts++;
            if (initializeSearch()) {
                observer.disconnect();
            } else if (attempts < maxAttempts) {
                setTimeout(tryInit, attempts * 200); // Increasing delay
            } else {
                observer.disconnect();
            }
        };

        setTimeout(tryInit, 200);
    }
});
