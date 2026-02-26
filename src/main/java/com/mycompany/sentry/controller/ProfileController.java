package com.mycompany.sentry.controller;

import com.mycompany.sentry.constant.AppConstants;
import com.mycompany.sentry.dto.ChangePasswordProfileRequest;
import com.mycompany.sentry.dto.TeacherApplicationDTO;
import com.mycompany.sentry.dto.UpdateProfileRequest;
import com.mycompany.sentry.entity.TeacherApplication;
import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.repository.TeacherApplicationRepository;
import com.mycompany.sentry.repository.UserRepository;
import com.mycompany.sentry.security.CustomUserDetails;
import com.mycompany.sentry.service.AwsS3Service;
import com.mycompany.sentry.service.EnrollmentService;
import com.mycompany.sentry.service.TeacherService;
import com.mycompany.sentry.service.UserService;
import java.time.LocalDateTime;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.Objects;
import java.util.Optional;

@Controller
@RequestMapping("/profile")
public class ProfileController {

    private final UserRepository userRepository;
    private final AwsS3Service awsS3Service;
    private final UserService userService;
    private final TeacherService teacherService;
    private final TeacherApplicationRepository teacherApplicationRepository;
    private final EnrollmentService enrollmentService;

    public ProfileController(UserRepository userRepository, 
                           AwsS3Service awsS3Service, UserService userService,
                           TeacherService teacherService, TeacherApplicationRepository teacherApplicationRepository,
                           EnrollmentService enrollmentService) {
        this.userRepository = userRepository;
        this.awsS3Service = awsS3Service;
        this.userService = userService;
        this.teacherService = teacherService;
        this.teacherApplicationRepository = teacherApplicationRepository;
        this.enrollmentService = enrollmentService;
    }

    // Trang chính profile với 4 mục
    @GetMapping
    @SuppressWarnings("null")
    public String viewProfile(Model model, Authentication authentication) {
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        // Lấy user mới nhất từ database để có avatar updated
        Integer userId = userDetails.getUser().getUserID();
        User user = userRepository.findById(userId).orElse(userDetails.getUser());
        model.addAttribute("user", user);
        
        // Load approved TeacherApplication if user is a teacher
        try {
            if (user.getRoleID() != null && user.getRoleID().equals(AppConstants.ROLE_TEACHER)) {
                Optional<TeacherApplication> approvedApp = teacherApplicationRepository.findApprovedByUserId(userId);
                if (approvedApp.isPresent()) {
                    model.addAttribute("approvedApplication", approvedApp.get());
                }
            }
            
            // Load TeacherApplication mới nhất để hiển thị trạng thái
            TeacherApplicationDTO latestApplication = teacherService.getLatestApplicationByUserId(userId);
            model.addAttribute("teacherApplication", latestApplication);
        } catch (Exception e) {
            // Log error but don't break the page
            System.err.println("Error loading teacher application: " + e.getMessage());
            e.printStackTrace();
            model.addAttribute("teacherApplication", null);
        }
        
        // Load enrolled courses with progress
        try {
            System.out.println("=== PROFILE CONTROLLER: Loading enrolled courses for userId=" + userId);
            java.util.List<com.mycompany.sentry.dto.EnrolledCourseDTO> courses = enrollmentService.getEnrolledCoursesWithProgress(userId);
            System.out.println("=== PROFILE CONTROLLER: Received " + courses.size() + " courses from service");
            courses.forEach(c -> System.out.println("  - CourseID: " + c.getCourseId() + ", Title: " + c.getTitle()));
            model.addAttribute("enrolledCourses", courses);
        } catch (Exception e) {
            System.err.println("=== PROFILE CONTROLLER ERROR: " + e.getMessage());
            e.printStackTrace();
            model.addAttribute("enrolledCourses", java.util.Collections.emptyList());
        }
        
        return "Profile/profile";
    }

    // Xem thông tin cá nhân
    @GetMapping("/info")
    @SuppressWarnings("null")
    public String viewInfo(Model model, Authentication authentication) {
        model.addAttribute("user", loadCurrentUser(authentication));
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        Integer userId = userDetails.getUser().getUserID();
        User user = userRepository.findById(userId).orElse(userDetails.getUser());
        model.addAttribute("user", user);
        return "Profile/info";
    }

    // Chỉnh sửa hồ sơ
    @GetMapping("/edit")
    @SuppressWarnings("null")
    public String editProfile(Model model, Authentication authentication) {
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        Integer userId = userDetails.getUser().getUserID();
        User user = userRepository.findById(userId).orElse(userDetails.getUser());
        
        // Create DTO from user entity
        UpdateProfileRequest profileRequest = new UpdateProfileRequest();
        profileRequest.setFullName(user.getFullName());
        profileRequest.setPhoneNumber(user.getPhoneNumber());
        profileRequest.setGender(user.getGender());
        profileRequest.setJapaneseLevel(user.getJapaneseLevel());
        
        // Load approved TeacherApplication for displaying current certificate
        try {
            if (user.getRoleID() != null && user.getRoleID().equals(AppConstants.ROLE_TEACHER)) {
                Optional<TeacherApplication> approvedApp = teacherApplicationRepository.findApprovedByUserId(userId);
                if (approvedApp.isPresent()) {
                    model.addAttribute("approvedApplication", approvedApp.get());
                }
            }
            
            // Load TeacherApplication mới nhất để hiển thị trạng thái
            TeacherApplicationDTO latestApplication = teacherService.getLatestApplicationByUserId(userId);
            model.addAttribute("teacherApplication", latestApplication);
        } catch (Exception e) {
            // Log error but don't break the page
            System.err.println("Error loading teacher application: " + e.getMessage());
            e.printStackTrace();
            model.addAttribute("teacherApplication", null);
        }
        
        model.addAttribute("user", user);
        model.addAttribute("profileRequest", profileRequest);
        return "Profile/edit";
    }

    // Thay đổi avatar
    @GetMapping("/avatar")
    @SuppressWarnings("null")
    public String changeAvatar(Model model, Authentication authentication) {
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        Integer userId = userDetails.getUser().getUserID();
        User user = userRepository.findById(userId).orElse(userDetails.getUser());
        model.addAttribute("user", user);
        return "Profile/avatar";
    }
    // Xem thông tin giới hạn tài khoản
    @GetMapping("/limits")
    @SuppressWarnings("null")
    public String viewLimits(Model model, Authentication authentication) {
        model.addAttribute("user", loadCurrentUser(authentication));
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        Integer userId = userDetails.getUser().getUserID();
        User user = userRepository.findById(userId).orElse(userDetails.getUser());
        model.addAttribute("user", user);
        return "Profile/limits";
    }

    // Đổi mật khẩu
    @GetMapping("/password")
    @SuppressWarnings("null")
    public String changePassword(Model model, Authentication authentication) {
        model.addAttribute("user", loadCurrentUser(authentication));
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        Integer userId = userDetails.getUser().getUserID();
        User user = userRepository.findById(userId).orElse(userDetails.getUser());
        model.addAttribute("user", user);
        model.addAttribute("changePasswordRequest", new ChangePasswordProfileRequest());
        return "Profile/change-password";
    }

    // Cập nhật mật khẩu
    @PostMapping("/password/update")
    @SuppressWarnings("null")
    public String updatePassword(
            @Valid @ModelAttribute("changePasswordRequest") ChangePasswordProfileRequest request,
            BindingResult bindingResult,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        Integer userId = userDetails.getUser().getUserID();
        User currentUser = userRepository.findById(userId).orElseThrow();
        String email = currentUser.getEmail();

        // Set email vào request để validation trong DTO có thể kiểm tra
        request.setEmail(email);

        // Kiểm tra validation errors (bao gồm cả validation password không chứa email)
        if (bindingResult.hasErrors()) {
            // Collect all error messages
            StringBuilder errorMessages = new StringBuilder();
            bindingResult.getAllErrors().forEach(error -> {
                if (errorMessages.length() > 0) {
                    errorMessages.append("; ");
                }
                errorMessages.append(error.getDefaultMessage());
            });
            
            model.addAttribute("user", currentUser);
            model.addAttribute("errorMessage", errorMessages.toString());
            // Clear passwords for security
            request.setOldPassword(null);
            request.setNewPassword(null);
            request.setConfirmPassword(null);
            return "Profile/change-password";
        }

        // Kiểm tra mật khẩu cũ
        if (request.getOldPassword() == null || request.getOldPassword().isBlank()) {
            model.addAttribute("user", currentUser);
            model.addAttribute("errorMessage", AppConstants.MSG_CHANGE_PASSWORD_OLD_REQUIRED);
            request.setOldPassword(null);
            request.setNewPassword(null);
            request.setConfirmPassword(null);
            return "Profile/change-password";
        }

        // Đổi mật khẩu với mật khẩu cũ
        boolean updated = userService.changePasswordWithOldPassword(
                email,
                request.getOldPassword(),
                request.getNewPassword()
        );

        if (updated) {
            redirectAttributes.addFlashAttribute("successMessage", AppConstants.MSG_CHANGE_PASSWORD_SUCCESS);
            return "redirect:/profile/password";
        } else {
            // Kiểm tra xem mật khẩu cũ có đúng không
            boolean oldPasswordCorrect = userService.authenticate(email, request.getOldPassword());
            String errorMessage;
            if (!oldPasswordCorrect) {
                errorMessage = AppConstants.MSG_CHANGE_PASSWORD_OLD_INCORRECT;
            } else {
                // Có thể là mật khẩu mới giống mật khẩu cũ
                errorMessage = AppConstants.MSG_CHANGE_PASSWORD_SAME_AS_OLD;
            }
            
            // Return to form with error
            model.addAttribute("user", currentUser);
            model.addAttribute("errorMessage", errorMessage);
            request.setOldPassword(null);
            request.setNewPassword(null);
            request.setConfirmPassword(null);
            return "Profile/change-password";
        }
    }

    // Cập nhật thông tin cá nhân
    @PostMapping("/update")
    @SuppressWarnings("null")
    public String updateProfile(
            @Valid @ModelAttribute("profileRequest") UpdateProfileRequest profileRequest,
            BindingResult bindingResult,
            @RequestParam(value = "avatarFile", required = false) MultipartFile avatarFile,
            @RequestParam(value = "certificateFile", required = false) MultipartFile certificateFile,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        Integer userId = userDetails.getUser().getUserID();
        User currentUser = userRepository.findById(userId).orElseThrow();

        // Validate avatar file if provided
        if (avatarFile != null && !avatarFile.isEmpty()) {
            // Check file size (max 5MB)
            if (avatarFile.getSize() > 5 * 1024 * 1024) {
                bindingResult.rejectValue("fullName", "error.avatar", "Kích thước file avatar phải nhỏ hơn 5MB");
            }
            
            // Check file type
            String contentType = avatarFile.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                bindingResult.rejectValue("fullName", "error.avatar", "File avatar phải là ảnh (JPG, PNG, GIF)");
            }
        }
        
        // Validate certificate file if provided
        if (certificateFile != null && !certificateFile.isEmpty()) {
            // Check file size (max 10MB)
            if (certificateFile.getSize() > 10 * 1024 * 1024) {
                bindingResult.rejectValue("fullName", "error.certificate", "Kích thước file chứng chỉ phải nhỏ hơn 10MB");
            }
            
            // Check file type (PDF only)
            String contentType = certificateFile.getContentType();
            if (contentType == null || !contentType.equals("application/pdf")) {
                bindingResult.rejectValue("fullName", "error.certificate", "File chứng chỉ phải là PDF");
            }
        }

        // If validation errors, return to edit page with error messages
        if (bindingResult.hasErrors()) {
            model.addAttribute("user", currentUser);
            // Get all error messages
            StringBuilder errorMessages = new StringBuilder();
            bindingResult.getAllErrors().forEach(error -> {
                if (errorMessages.length() > 0) {
                    errorMessages.append("; ");
                }
                errorMessages.append(error.getDefaultMessage());
            });
            model.addAttribute("errorMessage", errorMessages.toString());
            return "Profile/edit";
        }

        // Update basic information
        currentUser.setFullName(profileRequest.getFullName().trim());
        
        // Only update phone if provided
        if (profileRequest.getPhoneNumber() != null && !profileRequest.getPhoneNumber().trim().isEmpty()) {
            currentUser.setPhoneNumber(profileRequest.getPhoneNumber().trim());
        } else {
            currentUser.setPhoneNumber(null);
        }
        
        // Only update gender if provided
        if (profileRequest.getGender() != null && !profileRequest.getGender().trim().isEmpty()) {
            currentUser.setGender(profileRequest.getGender());
        } else {
            currentUser.setGender(null);
        }
        
        // Only update Japanese level if provided
        if (profileRequest.getJapaneseLevel() != null && !profileRequest.getJapaneseLevel().trim().isEmpty()) {
            currentUser.setJapaneseLevel(profileRequest.getJapaneseLevel());
        } else {
            currentUser.setJapaneseLevel(null);
        }
        
        // Update certificate - xử lý nộp lại đơn nếu user chưa là Teacher
        if (certificateFile != null && !certificateFile.isEmpty()) {
            try {
                // ⭐ KIỂM TRA: Nếu user đã có application APPROVED thì không cho nộp lại
                Optional<TeacherApplication> approvedApp = teacherApplicationRepository.findApprovedByUserId(userId);
                if (approvedApp.isPresent()) {
                    redirectAttributes.addFlashAttribute("errorMessage", "Bạn đã được duyệt làm giáo viên. Không thể nộp lại đơn đăng ký.");
                    return "redirect:/profile/edit";
                }
                
                // Upload certificate to S3
                String certificateUrl = awsS3Service.uploadCertificate(certificateFile, userId);
                
                // Nếu user chưa là Teacher (roleID != 3), tạo TeacherApplication mới
                // ⭐ GIỮ NGUYÊN roleID=1 (không đổi thành 3)
                TeacherApplication application = new TeacherApplication();
                application.setUser(currentUser);
                application.setStatus(TeacherApplication.ApplicationStatus.PENDING);
                application.setCertificate(certificateUrl);
                application.setSubmittedAt(LocalDateTime.now());
                teacherApplicationRepository.save(application);
                
                redirectAttributes.addFlashAttribute("successMessage", "Đã nộp đơn đăng ký giáo viên thành công! Vui lòng chờ admin duyệt.");
            } catch (IOException e) {
                redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi upload chứng chỉ: " + e.getMessage());
                return "redirect:/profile/edit";
            } catch (Exception e) {
                redirectAttributes.addFlashAttribute("errorMessage", "Không thể tải chứng chỉ lên: " + e.getMessage());
                return "redirect:/profile/edit";
            }
        }

        // Update avatar if provided
        if (avatarFile != null && !avatarFile.isEmpty()) {
            try {
                String fileUrl = awsS3Service.uploadAvatar(avatarFile, userId.intValue());
                currentUser.setAvatar(fileUrl);
            } catch (IOException e) {
                redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi upload avatar: " + e.getMessage());
                return "redirect:/profile/edit";
            } catch (Exception e) {
                redirectAttributes.addFlashAttribute("errorMessage", "Không thể tải avatar lên S3: " + e.getMessage());
                return "redirect:/profile/edit";
            }
        }

        userRepository.save(currentUser);
        redirectAttributes.addFlashAttribute("successMessage", "Cập nhật thông tin thành công!");
        return "redirect:/profile";
    }

    // Cập nhật avatar
    @PostMapping("/avatar/update")
    @SuppressWarnings("null")
    public String updateAvatar(
            @RequestParam(value = "avatarFile", required = false) MultipartFile avatarFile,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        Integer userId = userDetails.getUser().getUserID();
        User currentUser = userRepository.findById(userId).orElseThrow();

        if (avatarFile != null && !avatarFile.isEmpty()) {
            try {
                String fileUrl = awsS3Service.uploadAvatar(avatarFile, userId.intValue());
                currentUser.setAvatar(fileUrl);
                userRepository.save(currentUser);
                redirectAttributes.addFlashAttribute("successMessage", "Cập nhật avatar thành công!");
            } catch (IOException e) {
                redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi upload avatar: " + e.getMessage());
            } catch (Exception e) {
                redirectAttributes.addFlashAttribute("errorMessage", "Không thể tải avatar lên S3: " + e.getMessage());
            }
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng chọn file ảnh!");
        }

        return "redirect:/profile";
    }

    private User loadCurrentUser(Authentication authentication) {
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        int userId = resolveUserId(userDetails);
        Integer userIdWrapper = Integer.valueOf(userId);
        return userRepository.findById(Objects.requireNonNull(userIdWrapper)).orElse(userDetails.getUser());
    }

    private int resolveUserId(CustomUserDetails userDetails) {
        return Objects.requireNonNull(
                userDetails.getUser().getUserID(),
                "User ID is required for profile operations"
        ).intValue();
    }
}

