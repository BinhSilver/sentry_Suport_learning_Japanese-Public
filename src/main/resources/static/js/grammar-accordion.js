/**
 * Grammar Accordion Functionality
 * Handles expand/collapse for grammar items
 */

document.addEventListener('DOMContentLoaded', function() {
    const grammarHeaders = document.querySelectorAll('.grammar-header');

    grammarHeaders.forEach(function(header) {
        header.addEventListener('click', function() {
            const grammarItem = this.closest('.grammar-item');
            const isActive = grammarItem.classList.contains('active');

            // Close all other items (optional - remove if you want multiple open)
            // document.querySelectorAll('.grammar-item').forEach(function(item) {
            //     item.classList.remove('active');
            //     item.querySelector('.grammar-header').classList.remove('active');
            // });

            // Toggle current item
            if (isActive) {
                grammarItem.classList.remove('active');
                this.classList.remove('active');
            } else {
                grammarItem.classList.add('active');
                this.classList.add('active');
            }
        });
    });
});

