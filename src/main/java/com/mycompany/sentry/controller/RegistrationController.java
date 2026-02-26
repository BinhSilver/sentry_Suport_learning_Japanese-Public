package com.mycompany.sentry.controller;

import com.mycompany.sentry.constant.AppConstants;
import com.mycompany.sentry.dto.RegisterRequest;
import com.mycompany.sentry.dto.RegisterResponse;
import com.mycompany.sentry.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * Controller xử lý đăng ký người dùng mới
 *
 * Endpoint: POST /register/user
 * - Nhận thông tin đăng ký từ client (email, password, fullName, ...)
 * - Lưu user vào database với isActive = false (chưa xác thực OTP)
 * - Gửi OTP đến email
 * - User sẽ được kích hoạt (isActive = true) khi verify OTP thành công
 */
@RestController
@RequestMapping("/register")
public class RegistrationController {

    @Autowired
    private UserService userService;

    /**
     * Endpoint đăng ký người dùng mới
     *
     * @param request Thông tin đăng ký (email, password, fullName, phoneNumber, japaneseLevel, gender, roleID)
     * @param certificateFile File certificate (PDF) nếu đăng ký làm giáo viên
     * @param bindingResult Kết quả validation
     * @return RegisterResponse chứa thông tin kết quả đăng ký
     */
    @PostMapping("/user")
    public ResponseEntity<RegisterResponse> registerUser(
            @Valid @ModelAttribute RegisterRequest request,
            @RequestParam(value = "certificate", required = false) MultipartFile certificateFile,
            BindingResult bindingResult) {

        // Kiểm tra validation errors
        if (bindingResult.hasErrors()) {
            String errorMessage = bindingResult.getAllErrors().get(0).getDefaultMessage();
            RegisterResponse response = new RegisterResponse(
                false,
                errorMessage,
                null,
                null
            );
            return ResponseEntity.badRequest().body(response);
        }
        
        // Validation: Nếu roleID=3 (Teacher) thì certificate bắt buộc
        if (request.getRoleID() != null && request.getRoleID().equals(AppConstants.ROLE_TEACHER)) {
            if (certificateFile == null || certificateFile.isEmpty()) {
                RegisterResponse response = new RegisterResponse(
                    false,
                    "Certificate is required for teacher registration",
                    null,
                    null
                );
                return ResponseEntity.badRequest().body(response);
            }
            
            // Validate file extension
            String originalFilename = certificateFile.getOriginalFilename();
            if (originalFilename == null || !originalFilename.toLowerCase().endsWith(AppConstants.ALLOWED_CERTIFICATE_EXTENSION)) {
                RegisterResponse response = new RegisterResponse(
                    false,
                    "Certificate must be a PDF file",
                    null,
                    null
                );
                return ResponseEntity.badRequest().body(response);
            }
            
            // Validate file size
            if (certificateFile.getSize() > AppConstants.MAX_CERTIFICATE_FILE_SIZE) {
                RegisterResponse response = new RegisterResponse(
                    false,
                    "Certificate file size must not exceed 10MB",
                    null,
                    null
                );
                return ResponseEntity.badRequest().body(response);
            }
        }

        try {
            // Lưu user vào DB với isActive = false và gửi OTP
            // User sẽ được kích hoạt (isActive = true) khi verify OTP thành công
            userService.registerUserWithOTP(request, certificateFile);

            // Tạo response thành công - yêu cầu verify OTP
            RegisterResponse response = new RegisterResponse(
                true,
                AppConstants.MSG_REGISTRATION_SUCCESS,
                null, // userID sẽ có sau khi verify OTP (user đã được tạo với isActive = false)
                request.getEmail()
            );
            return ResponseEntity.status(HttpStatus.CREATED).body(response);

        } catch (RuntimeException e) {
            // Xử lý lỗi (ví dụ: email đã tồn tại)
            RegisterResponse response = new RegisterResponse(
                false,
                e.getMessage(),
                null,
                null
            );
            return ResponseEntity.status(HttpStatus.CONFLICT).body(response);

        } catch (Exception e) {
            // Xử lý lỗi không mong muốn
            RegisterResponse response = new RegisterResponse(
                false,
                AppConstants.MSG_REGISTRATION_ERROR + ": " + e.getMessage(),
                null,
                null
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
}

