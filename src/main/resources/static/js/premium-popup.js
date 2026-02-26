/**
 * Premium Upgrade Popup Handler
 * Handles showing/hiding premium upgrade popup and user interactions
 */

(function() {
    'use strict';

    // Premium Upgrade Popup elements
    let premiumUpgradePopup = null;
    let confirmUpgradeBtn = null;
    let cancelUpgradeBtn = null;

    /**
     * Initialize premium popup - call this after DOM is loaded
     */
    function initPremiumPopup() {
        premiumUpgradePopup = document.getElementById('premiumUpgradePopup');
        confirmUpgradeBtn = document.getElementById('confirmUpgradeBtn');
        cancelUpgradeBtn = document.getElementById('cancelUpgradeBtn');

        // Premium upgrade popup handlers
        if (confirmUpgradeBtn) {
            confirmUpgradeBtn.addEventListener('click', () => {
                hidePremiumUpgradePopup();
                window.location.href = '/premium';
            });
        }

        if (cancelUpgradeBtn) {
            cancelUpgradeBtn.addEventListener('click', () => {
                hidePremiumUpgradePopup();
            });
        }

        // Close popup when clicking outside
        if (premiumUpgradePopup) {
            premiumUpgradePopup.addEventListener('click', (e) => {
                if (e.target === premiumUpgradePopup) {
                    hidePremiumUpgradePopup();
                }
            });
        }
    }

    /**
     * Show premium upgrade popup
     */
    function showPremiumUpgradePopup() {
        if (premiumUpgradePopup) {
            premiumUpgradePopup.style.display = 'flex';
            premiumUpgradePopup.classList.add('active');
        }
    }

    /**
     * Hide premium upgrade popup
     */
    function hidePremiumUpgradePopup() {
        if (premiumUpgradePopup) {
            premiumUpgradePopup.style.display = 'none';
            premiumUpgradePopup.classList.remove('active');
        }
    }

    // Export functions to global scope
    window.PremiumPopup = {
        init: initPremiumPopup,
        show: showPremiumUpgradePopup,
        hide: hidePremiumUpgradePopup
    };

    // Auto-initialize when DOM is ready
    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', initPremiumPopup);
    } else {
        initPremiumPopup();
    }
})();

