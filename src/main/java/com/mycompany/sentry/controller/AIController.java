package com.mycompany.sentry.controller;

import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.security.CustomUserDetails;
import com.mycompany.sentry.util.PremiumCheckUtil;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/AI")
public class AIController {

    @GetMapping("/aIcall")
    public String showAICallPage(Authentication authentication, Model model) {
        if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails) {
            CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
            User currentUser = userDetails.getUser();
            
            // ✅ Real-time check: Sử dụng utility để kiểm tra premium
            model.addAttribute("authUser", currentUser);
            model.addAttribute("showUpgrade", PremiumCheckUtil.needsUpgrade(currentUser));
        } else {
            model.addAttribute("showUpgrade", true);
        }
        return "AI/aIcall";
    }
}
