// Upgrade Premium Page JavaScript

document.addEventListener('DOMContentLoaded', function() {
    // Add smooth scroll behavior
    document.documentElement.style.scrollBehavior = 'smooth';

    // Animate elements on scroll
    const observerOptions = {
        threshold: 0.1,
        rootMargin: '0px 0px -50px 0px'
    };

    const observer = new IntersectionObserver(function(entries) {
        entries.forEach(entry => {
            if (entry.isIntersecting) {
                entry.target.style.opacity = '1';
                entry.target.style.transform = 'translateY(0)';
            }
        });
    }, observerOptions);

    // Observe feature items
    const featureItems = document.querySelectorAll('.feature-item');
    featureItems.forEach((item, index) => {
        item.style.opacity = '0';
        item.style.transform = 'translateY(20px)';
        item.style.transition = `opacity 0.6s ease ${index * 0.1}s, transform 0.6s ease ${index * 0.1}s`;
        observer.observe(item);
    });

    // Add click tracking for analytics (optional)
    const ctaButton = document.querySelector('.cta-button');
    if (ctaButton) {
        ctaButton.addEventListener('click', function() {
            console.log('User clicked upgrade button from AI Call page');
            // You can add analytics tracking here
        });
    }

    // Add keyboard navigation support
    document.addEventListener('keydown', function(e) {
        // ESC key to go back
        if (e.key === 'Escape') {
            const backButton = document.querySelector('.back-button');
            if (backButton) {
                backButton.click();
            }
        }
    });

    // Add loading state for buttons (if needed for future AJAX calls)
    const buttons = document.querySelectorAll('.cta-button, .back-button');
    buttons.forEach(button => {
        button.addEventListener('click', function(e) {
            // Add loading state if needed
            if (this.classList.contains('cta-button')) {
                const originalText = this.querySelector('span').textContent;
                this.querySelector('span').textContent = 'Đang chuyển hướng...';
                this.style.opacity = '0.7';
                this.style.pointerEvents = 'none';
                
                // Reset after navigation (if navigation fails)
                setTimeout(() => {
                    this.querySelector('span').textContent = originalText;
                    this.style.opacity = '1';
                    this.style.pointerEvents = 'auto';
                }, 3000);
            }
        });
    });
});

