package com.mycompany.sentry.controller;

import com.mycompany.sentry.dto.PremiumPlanDTO;
import com.mycompany.sentry.dto.PremiumPlanRequest;
import com.mycompany.sentry.dto.SummaryStatsDTO;
import com.mycompany.sentry.service.AdminService;
import com.mycompany.sentry.service.PremiumPlansService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.security.access.annotation.Secured;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Locale;

@Controller
@RequestMapping("/sale")
@RequiredArgsConstructor
@Secured("ROLE_ADMIN")
public class SaleController {

    private final AdminService adminService;
    private final PremiumPlansService premiumPlansService;
    private final MessageSource messageSource;

    /**
     * Redirect từ /sale sang /sale/revenue
     */
    @GetMapping
    public String redirectToRevenue() {
        return "redirect:/sale/revenue";
    }

    /**
     * Hiển thị trang xem doanh thu và quản lý premium plans
     */
    @GetMapping("/revenue")
    public String showRevenuePage(
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        // Lấy thống kê doanh thu
        SummaryStatsDTO stats = adminService.getSummaryStats();
        model.addAttribute("stats", stats);

        // Lấy danh sách premium plans với pagination (5 plans mỗi trang)
        int pageSize = 5;
        Pageable pageable = PageRequest.of(page, pageSize);
        Page<PremiumPlanDTO> plansPage = premiumPlansService.findAll(pageable);
        
        model.addAttribute("plans", plansPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", plansPage.getTotalPages());
        model.addAttribute("totalPlans", plansPage.getTotalElements());
        model.addAttribute("hasPlans", !plansPage.isEmpty());

        // Thêm form object cho modal tạo mới
        if (!model.containsAttribute("planForm")) {
            model.addAttribute("planForm", new PremiumPlanRequest());
        }

        return "Admin/sale-revenue";
    }

    /**
     * Hiển thị trang xem số lượng người đăng ký
     */
    @GetMapping("/registrations")
    public String showRegistrationsPage(Model model) {
        // Lấy thống kê
        SummaryStatsDTO stats = adminService.getSummaryStats();
        model.addAttribute("stats", stats);

        return "Admin/sale-registrations";
    }

    /**
     * Tạo mới premium plan
     */
    @PostMapping("/plans/create")
    public String createPlan(
            @Valid @ModelAttribute("planForm") PremiumPlanRequest request,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Locale locale) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.planForm", bindingResult);
            redirectAttributes.addFlashAttribute("planForm", request);
            redirectAttributes.addFlashAttribute("error", messageSource.getMessage("sale.validationError", null, locale));
            return "redirect:/sale/revenue";
        }

        try {
            premiumPlansService.create(request);
            redirectAttributes.addFlashAttribute("success", messageSource.getMessage("sale.createSuccess", null, locale));
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", messageSource.getMessage("sale.createError", new Object[]{e.getMessage()}, locale));
        }

        return "redirect:/sale/revenue?page=0";
    }

    /**
     * Cập nhật premium plan
     */
    @PostMapping("/plans/update/{id}")
    public String updatePlan(
            @PathVariable Integer id,
            @Valid @ModelAttribute("planForm") PremiumPlanRequest request,
            BindingResult bindingResult,
            @RequestParam(defaultValue = "0") int page,
            RedirectAttributes redirectAttributes,
            Locale locale) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.planForm", bindingResult);
            redirectAttributes.addFlashAttribute("planForm", request);
            redirectAttributes.addFlashAttribute("error", messageSource.getMessage("sale.validationError", null, locale));
            return "redirect:/sale/revenue?page=" + page;
        }

        try {
            premiumPlansService.update(id, request);
            redirectAttributes.addFlashAttribute("success", messageSource.getMessage("sale.updateSuccess", null, locale));
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", messageSource.getMessage("plan.updateNotFound", null, locale));
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", messageSource.getMessage("sale.updateError", new Object[]{e.getMessage()}, locale));
        }

        return "redirect:/sale/revenue?page=" + page;
    }

    /**
     * Xóa premium plan
     */
    @PostMapping("/plans/delete/{id}")
    public String deletePlan(
            @PathVariable Integer id,
            @RequestParam(defaultValue = "0") int page,
            RedirectAttributes redirectAttributes,
            Locale locale) {

        try {
            premiumPlansService.delete(id);
            redirectAttributes.addFlashAttribute("success", messageSource.getMessage("sale.deleteSuccess", null, locale));
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", messageSource.getMessage("plan.deleteNotFound", null, locale));
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", messageSource.getMessage("sale.deleteError", new Object[]{e.getMessage()}, locale));
        }

        return "redirect:/sale/revenue?page=" + page;
    }

    /**
     * Lấy thông tin premium plan để edit (AJAX)
     */
    @GetMapping("/plans/{id}")
    @ResponseBody
    public PremiumPlanDTO getPlanById(@PathVariable Integer id, Locale locale) {
        return premiumPlansService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        messageSource.getMessage("plan.getByIdNotFound", new Object[]{id}, locale)));
    }
}

