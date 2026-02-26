package com.mycompany.sentry.controller;

import com.mycompany.sentry.dto.PremiumPlanDTO;
import com.mycompany.sentry.service.PremiumPlansService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class PremiumController {

    private final PremiumPlansService premiumPlansService;

    /**
     * Hiển thị trang lựa chọn premium plans
     * GET /premium
     */
    @GetMapping("/premium")
    public String showPremiumPlans(Model model) {
        List<PremiumPlanDTO> plans = premiumPlansService.findAll();
        model.addAttribute("plans", plans);
        return "Premium/premium";
    }
}

