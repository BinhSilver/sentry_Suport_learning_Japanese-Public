package com.mycompany.sentry.service;

import com.mycompany.sentry.constant.AppConstants;
import com.mycompany.sentry.dto.TeacherApplicationDTO;
import com.mycompany.sentry.dto.TeacherApplicationHistoryDTO;
import com.mycompany.sentry.entity.TeacherApplication;
import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.repository.TeacherApplicationRepository;
import com.mycompany.sentry.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
public class TeacherService {
    
    private static final Logger logger = LoggerFactory.getLogger(TeacherService.class);
    
    @Autowired
    private TeacherApplicationRepository teacherApplicationRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private OTPService otpService;
    
    /**
     * Lấy danh sách đơn đăng ký giáo viên đang chờ duyệt
     * @return Danh sách TeacherApplicationDTO
     */
    public List<TeacherApplicationDTO> getPendingApplications() {
        try {
            logger.debug("Loading pending teacher applications...");
            List<TeacherApplication> applications = teacherApplicationRepository
                    .findByStatusAndUserIsActiveTrue(TeacherApplication.ApplicationStatus.PENDING);
            
            logger.debug("Found {} pending applications", applications.size());
            
            List<TeacherApplicationDTO> dtos = new ArrayList<>();
            for (TeacherApplication app : applications) {
                try {
                    TeacherApplicationDTO dto = convertToDTO(app);
                    if (dto != null) {
                        dtos.add(dto);
                    }
                } catch (Exception e) {
                    logger.error("Error converting application {} to DTO", 
                            app != null ? app.getApplicationID() : "null", e);
                    // Continue processing other applications
                }
            }
            
            logger.debug("Successfully converted {} applications to DTOs", dtos.size());
            return dtos;
        } catch (Exception e) {
            logger.error("Error loading pending applications", e);
            return List.of();
        }
    }
    
    /**
     * Duyệt đơn đăng ký giáo viên
     * @param applicationId ID của đơn đăng ký
     * @param adminUserId ID của admin duyệt
     * @throws IllegalArgumentException nếu application không tồn tại hoặc không ở trạng thái PENDING
     */
    @Transactional(rollbackFor = Exception.class)
    public void approveApplication(Integer applicationId, Integer adminUserId) {
        TeacherApplication application = teacherApplicationRepository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found with ID: " + applicationId));
        
        if (application.getStatus() != TeacherApplication.ApplicationStatus.PENDING) {
            throw new IllegalStateException("Application is not in PENDING status");
        }
        
        User user = application.getUser();
        if (user == null || !Boolean.TRUE.equals(user.getIsActive())) {
            throw new IllegalStateException("User is not active");
        }
        
        User adminUser = userRepository.findById(adminUserId)
                .orElseThrow(() -> new IllegalArgumentException("Admin user not found"));
        
        // Update application status
        application.setStatus(TeacherApplication.ApplicationStatus.APPROVED);
        application.setReviewedAt(LocalDateTime.now());
        application.setReviewedBy(adminUser);
        teacherApplicationRepository.save(application);
        
        // Update user role to Teacher
        user.setRoleID(AppConstants.ROLE_TEACHER);
        userRepository.save(user);
        
        // Send approval email (async)
        otpService.sendTeacherApprovalEmailAsync(user.getEmail(), user.getFullName());
        
        logger.info("Application {} approved by admin {}. User {} is now a Teacher (roleID={}).", 
                applicationId, adminUserId, user.getUserID(), AppConstants.ROLE_TEACHER);
    }
    
    /**
     * Từ chối đơn đăng ký giáo viên
     * @param applicationId ID của đơn đăng ký
     * @param rejectionReason Lý do từ chối
     * @param adminUserId ID của admin từ chối
     * @throws IllegalArgumentException nếu application không tồn tại hoặc không ở trạng thái PENDING
     */
    @Transactional(rollbackFor = Exception.class)
    public void rejectApplication(Integer applicationId, String rejectionReason, Integer adminUserId) {
        if (rejectionReason == null || rejectionReason.trim().isEmpty()) {
            throw new IllegalArgumentException("Rejection reason is required");
        }
        
        TeacherApplication application = teacherApplicationRepository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found with ID: " + applicationId));
        
        if (application.getStatus() != TeacherApplication.ApplicationStatus.PENDING) {
            throw new IllegalStateException("Application is not in PENDING status");
        }
        
        User user = application.getUser();
        if (user == null || !Boolean.TRUE.equals(user.getIsActive())) {
            throw new IllegalStateException("User is not active");
        }
        
        User adminUser = userRepository.findById(adminUserId)
                .orElseThrow(() -> new IllegalArgumentException("Admin user not found"));
        
        // Update application status
        application.setStatus(TeacherApplication.ApplicationStatus.REJECTED);
        application.setRejectionReason(rejectionReason);
        application.setReviewedAt(LocalDateTime.now());
        application.setReviewedBy(adminUser);
        teacherApplicationRepository.save(application);
        
        // Keep user role as FreeUser (roleID=1) - DO NOT CHANGE
        // User role remains unchanged
        
        // Send rejection email (async)
        otpService.sendTeacherRejectionEmailAsync(user.getEmail(), user.getFullName(), rejectionReason);
        
        logger.info("Application {} rejected by admin {}. User {} remains FreeUser.", 
                applicationId, adminUserId, user.getUserID());
    }
    
    /**
     * Lấy đơn đăng ký mới nhất của user
     * @param userId ID của user
     * @return TeacherApplicationDTO hoặc null nếu không có
     */
    public TeacherApplicationDTO getLatestApplicationByUserId(Integer userId) {
        Optional<TeacherApplication> applicationOpt = teacherApplicationRepository.findLatestByUserId(userId);
        return applicationOpt.map(this::convertToDTO).orElse(null);
    }
    
    /**
     * Lấy lịch sử tất cả các đơn đăng ký của user
     * @param userId ID của user
     * @return Danh sách TeacherApplicationHistoryDTO sắp xếp theo thời gian nộp (mới nhất → cũ nhất)
     */
    public List<TeacherApplicationHistoryDTO> getApplicationHistory(Integer userId) {
        List<TeacherApplication> applications = teacherApplicationRepository
                .findByUserUserIDOrderBySubmittedAtDesc(userId);
        
        return IntStream.range(0, applications.size())
                .mapToObj(i -> {
                    TeacherApplication app = applications.get(i);
                    int version = applications.size() - i; // Version: 1 (cũ nhất) → n (mới nhất)
                    return convertToHistoryDTO(app, version);
                })
                .collect(Collectors.toList());
    }
    
    /**
     * Convert TeacherApplication entity to History DTO
     */
    private TeacherApplicationHistoryDTO convertToHistoryDTO(TeacherApplication application, int version) {
        TeacherApplicationHistoryDTO dto = new TeacherApplicationHistoryDTO();
        dto.setApplicationId(application.getApplicationID());
        dto.setVersion(version);
        dto.setStatus(application.getStatus());
        dto.setSubmittedAt(application.getSubmittedAt());
        dto.setReviewedAt(application.getReviewedAt());
        dto.setRejectionReason(application.getRejectionReason());
        dto.setCertificateURL(application.getCertificate());
        
        if (application.getReviewedBy() != null) {
            dto.setReviewedByName(application.getReviewedBy().getFullName());
        }
        
        return dto;
    }
    
    /**
     * Convert TeacherApplication entity to DTO
     */
    private TeacherApplicationDTO convertToDTO(TeacherApplication application) {
        if (application == null) {
            return null;
        }
        
        try {
            TeacherApplicationDTO dto = new TeacherApplicationDTO();
            dto.setApplicationId(application.getApplicationID());
            
            User user = application.getUser();
            if (user != null) {
                dto.setUserId(user.getUserID());
                dto.setFullName(user.getFullName() != null ? user.getFullName() : "");
                dto.setEmail(user.getEmail() != null ? user.getEmail() : "");
                dto.setPhoneNumber(user.getPhoneNumber());
                dto.setJapaneseLevel(user.getJapaneseLevel());
            } else {
                // If user is null, set default values
                dto.setUserId(null);
                dto.setFullName("");
                dto.setEmail("");
                dto.setPhoneNumber(null);
                dto.setJapaneseLevel(null);
            }
            
            dto.setCertificateURL(application.getCertificate() != null ? application.getCertificate() : "");
            dto.setSubmittedAt(application.getSubmittedAt());
            dto.setStatus(application.getStatus());
            dto.setRejectionReason(application.getRejectionReason());
            dto.setReviewedAt(application.getReviewedAt());
            
            if (application.getReviewedBy() != null) {
                dto.setReviewedByName(application.getReviewedBy().getFullName() != null ? 
                    application.getReviewedBy().getFullName() : "");
            } else {
                dto.setReviewedByName(null);
            }
            
            return dto;
        } catch (Exception e) {
            logger.error("Error converting TeacherApplication to DTO: applicationId={}", 
                    application.getApplicationID(), e);
            return null;
        }
    }
}

