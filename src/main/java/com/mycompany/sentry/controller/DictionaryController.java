package com.mycompany.sentry.controller;

import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.security.CustomUserDetails;
import com.mycompany.sentry.util.PremiumCheckUtil;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Controller cho Dictionary Search Page
 */
@Controller
@RequestMapping("/dictionary")
public class DictionaryController {

    @GetMapping("/search")
    public String search(Authentication authentication, Model model) {
        // Kiểm tra premium status để hiển thị trong view
        if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails) {
            CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
            User currentUser = userDetails.getUser();
            model.addAttribute("authUser", currentUser);
            model.addAttribute("isPremium", PremiumCheckUtil.isPremiumValid(currentUser));
            model.addAttribute("showUpgrade", PremiumCheckUtil.needsUpgrade(currentUser));
        } else {
            model.addAttribute("isPremium", false);
            model.addAttribute("showUpgrade", true);
        }
        return "Dictionary/search";
    }
}

