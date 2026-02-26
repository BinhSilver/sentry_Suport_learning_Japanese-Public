package com.mycompany.sentry.controller;

import com.mycompany.sentry.dto.PremiumPlanDTO;
import com.mycompany.sentry.dto.PremiumPlanRequest;
import com.mycompany.sentry.service.PremiumPlansService;
import com.mycompany.sentry.util.ResponseUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.annotation.Secured;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/premium-plans")
@RequiredArgsConstructor
public class PremiumPlansController {

    private final PremiumPlansService premiumPlansService;
    private final MessageSource messageSource;

    /**
     * Lấy tất cả premium plans
     * GET /api/premium-plans
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getAllPlans(Locale locale) {
        List<PremiumPlanDTO> plans = premiumPlansService.findAll();
        return ResponseEntity.ok(ResponseUtil.success(
                messageSource.getMessage("plan.getAllSuccess", null, locale), plans));
    }

    /**
     * Lấy premium plan theo ID
     * GET /api/premium-plans/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getPlanById(@PathVariable Integer id, Locale locale) {
        return premiumPlansService.findById(id)
                .map(plan -> ResponseEntity.ok(ResponseUtil.success(
                        messageSource.getMessage("plan.getByIdSuccess", null, locale), plan)))
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(ResponseUtil.error(
                                messageSource.getMessage("plan.getByIdNotFound", new Object[]{id}, locale))));
    }

    /**
     * Tạo mới premium plan
     * POST /api/premium-plans
     * Yêu cầu quyền ADMIN
     */
    @PostMapping
    @Secured("ROLE_ADMIN")
    public ResponseEntity<Map<String, Object>> createPlan(
            @Valid @RequestBody PremiumPlanRequest request,
            BindingResult bindingResult,
            Locale locale) {
        
        if (bindingResult.hasErrors()) {
            String errorMessage = bindingResult.getFieldErrors().stream()
                    .map(error -> messageSource.getMessage("plan.fieldError", 
                            new Object[]{error.getField(), error.getDefaultMessage()}, locale))
                    .reduce((msg1, msg2) -> msg1 + "; " + msg2)
                    .orElse(messageSource.getMessage("plan.invalidData", null, locale));
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(ResponseUtil.error(errorMessage));
        }

        try {
            PremiumPlanDTO createdPlan = premiumPlansService.create(request);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ResponseUtil.success(
                            messageSource.getMessage("plan.createSuccess", null, locale), createdPlan));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ResponseUtil.error(
                            messageSource.getMessage("plan.createError", new Object[]{e.getMessage()}, locale)));
        }
    }

    /**
     * Cập nhật premium plan
     * PUT /api/premium-plans/{id}
     * Yêu cầu quyền ADMIN
     */
    @PutMapping("/{id}")
    @Secured("ROLE_ADMIN")
    public ResponseEntity<Map<String, Object>> updatePlan(
            @PathVariable Integer id,
            @Valid @RequestBody PremiumPlanRequest request,
            BindingResult bindingResult,
            Locale locale) {
        
        if (bindingResult.hasErrors()) {
            String errorMessage = bindingResult.getFieldErrors().stream()
                    .map(error -> messageSource.getMessage("plan.fieldError", 
                            new Object[]{error.getField(), error.getDefaultMessage()}, locale))
                    .reduce((msg1, msg2) -> msg1 + "; " + msg2)
                    .orElse(messageSource.getMessage("plan.invalidData", null, locale));
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(ResponseUtil.error(errorMessage));
        }

        try {
            PremiumPlanDTO updatedPlan = premiumPlansService.update(id, request);
            return ResponseEntity.ok(ResponseUtil.success(
                    messageSource.getMessage("plan.updateSuccess", null, locale), updatedPlan));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ResponseUtil.error(
                            messageSource.getMessage("plan.updateNotFound", null, locale)));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ResponseUtil.error(
                            messageSource.getMessage("plan.updateError", new Object[]{e.getMessage()}, locale)));
        }
    }

    /**
     * Xóa premium plan
     * DELETE /api/premium-plans/{id}
     * Yêu cầu quyền ADMIN
     */
    @DeleteMapping("/{id}")
    @Secured("ROLE_ADMIN")
    public ResponseEntity<Map<String, Object>> deletePlan(@PathVariable Integer id, Locale locale) {
        try {
            premiumPlansService.delete(id);
            return ResponseEntity.ok(ResponseUtil.success(
                    messageSource.getMessage("plan.deleteSuccess", null, locale)));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ResponseUtil.error(
                            messageSource.getMessage("plan.deleteNotFound", null, locale)));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ResponseUtil.error(
                            messageSource.getMessage("plan.deleteError", new Object[]{e.getMessage()}, locale)));
        }
    }

    /**
     * Lấy tất cả premium plans sắp xếp theo giá tăng dần
     * GET /api/premium-plans/sorted/price
     */
    @GetMapping("/sorted/price")
    public ResponseEntity<Map<String, Object>> getAllPlansSortedByPrice(Locale locale) {
        List<PremiumPlanDTO> plans = premiumPlansService.findAllOrderByPriceAsc();
        return ResponseEntity.ok(ResponseUtil.success(
                messageSource.getMessage("plan.sortedByPriceSuccess", null, locale), plans));
    }

    /**
     * Lấy tất cả premium plans sắp xếp theo thời hạn tăng dần
     * GET /api/premium-plans/sorted/duration
     */
    @GetMapping("/sorted/duration")
    public ResponseEntity<Map<String, Object>> getAllPlansSortedByDuration(Locale locale) {
        List<PremiumPlanDTO> plans = premiumPlansService.findAllOrderByDurationAsc();
        return ResponseEntity.ok(ResponseUtil.success(
                messageSource.getMessage("plan.sortedByDurationSuccess", null, locale), plans));
    }
}

