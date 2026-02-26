package com.mycompany.sentry.service;

import com.mycompany.sentry.dto.PremiumPlanDTO;
import com.mycompany.sentry.dto.PremiumPlanRequest;
import com.mycompany.sentry.entity.PremiumPlans;
import com.mycompany.sentry.repository.PremiumPlansRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PremiumPlansService {

    private final PremiumPlansRepository premiumPlansRepository;

    @PersistenceContext
    private EntityManager entityManager;

    /**
     * Lấy tất cả các premium plans
     */
    @Transactional(readOnly = true)
    public List<PremiumPlanDTO> findAll() {
        return premiumPlansRepository.findAll()
                .stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Lấy tất cả các premium plans với pagination
     */
    @Transactional(readOnly = true)
    public Page<PremiumPlanDTO> findAll(Pageable pageable) {
        return premiumPlansRepository.findAll(pageable)
                .map(this::convertToDTO);
    }

    /**
     * Lấy premium plan theo ID
     */
    @SuppressWarnings("null")
    @Transactional(readOnly = true)
    public Optional<PremiumPlanDTO> findById(Integer planID) {
        return premiumPlansRepository.findById(planID)
                .map(this::convertToDTO);
    }

    /**
     * Tạo mới premium plan
     */
    @Transactional
    public PremiumPlanDTO create(PremiumPlanRequest request) {
        PremiumPlans plan = new PremiumPlans();
        plan.setPlanName(request.getPlanName());
        plan.setPrice(request.getPrice());
        plan.setDurationInMonths(request.getDurationInMonths());
        plan.setDescription(request.getDescription());

        PremiumPlans savedPlan = premiumPlansRepository.save(plan);
        return convertToDTO(savedPlan);
    }

    /**
     * Cập nhật premium plan
     */
    @SuppressWarnings("null")
    @Transactional
    public PremiumPlanDTO update(Integer planID, PremiumPlanRequest request) {
        PremiumPlans plan = premiumPlansRepository.findById(planID)
                .orElseThrow(() -> new IllegalArgumentException("Premium plan không tồn tại với ID: " + planID));

        plan.setPlanName(request.getPlanName());
        plan.setPrice(request.getPrice());
        plan.setDurationInMonths(request.getDurationInMonths());
        plan.setDescription(request.getDescription());

        PremiumPlans updatedPlan = premiumPlansRepository.save(plan);
        return convertToDTO(updatedPlan);
    }

    /**
     * Xóa premium plan và reset AUTO_INCREMENT để ID liên tục
     */
    @SuppressWarnings("null")
    @Transactional
    public void delete(Integer planID) {
        if (!premiumPlansRepository.existsById(planID)) {
            throw new IllegalArgumentException("Premium plan không tồn tại với ID: " + planID);
        }
        
        // Xóa plan
        premiumPlansRepository.deleteById(planID);
        
        // Reset AUTO_INCREMENT để ID mới sẽ liên tục (không có khoảng trống)
        // Lưu ý: Chỉ reset nếu không có foreign key references (đã được kiểm tra khi xóa)
        try {
            resetAutoIncrement();
        } catch (Exception e) {
            // Nếu reset thất bại, log nhưng không throw exception
            // Vì việc xóa đã thành công, reset chỉ là tối ưu hóa
            System.err.println("Không thể reset AUTO_INCREMENT: " + e.getMessage());
        }
    }

    /**
     * Reset AUTO_INCREMENT về giá trị tiếp theo sau ID cao nhất hiện tại
     * Đảm bảo ID mới sẽ liên tục với ID hiện có
     */
    private void resetAutoIncrement() {
        // Lấy ID cao nhất hiện tại
        Integer maxID = premiumPlansRepository.getMaxPlanID();
        if (maxID == null) {
            maxID = 0;
        }
        
        // Set AUTO_INCREMENT = maxID + 1
        int nextID = maxID + 1;
        String sql = "ALTER TABLE PremiumPlans AUTO_INCREMENT = " + nextID;
        entityManager.createNativeQuery(sql).executeUpdate();
    }

    /**
     * Kiểm tra premium plan có tồn tại không
     */
    @SuppressWarnings("null")
    @Transactional(readOnly = true)
    public boolean existsById(Integer planID) {
        return premiumPlansRepository.existsById(planID);
    }

    /**
     * Lấy tất cả premium plans sắp xếp theo giá tăng dần
     */
    @Transactional(readOnly = true)
    public List<PremiumPlanDTO> findAllOrderByPriceAsc() {
        return premiumPlansRepository.findAllByOrderByPriceAsc()
                .stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Lấy tất cả premium plans sắp xếp theo thời hạn tăng dần
     */
    @Transactional(readOnly = true)
    public List<PremiumPlanDTO> findAllOrderByDurationAsc() {
        return premiumPlansRepository.findAllByOrderByDurationInMonthsAsc()
                .stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Chuyển đổi Entity sang DTO
     */
    private PremiumPlanDTO convertToDTO(PremiumPlans plan) {
        return new PremiumPlanDTO(
                plan.getPlanID(),
                plan.getPlanName(),
                plan.getPrice(),
                plan.getDurationInMonths(),
                plan.getDescription()
        );
    }
}

