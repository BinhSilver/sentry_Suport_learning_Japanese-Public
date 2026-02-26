package com.mycompany.sentry.service;

import com.mycompany.sentry.constant.AppConstants;
import com.mycompany.sentry.dto.RegisterRequest;
import com.mycompany.sentry.dto.UserManagementDTO;
import com.mycompany.sentry.entity.TeacherApplication;
import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.repository.TeacherApplicationRepository;
import com.mycompany.sentry.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class UserService {
    private final UserRepository userRepository;
    
    private final PasswordEncoder passwordEncoder;
    
    private final OTPService otpService;
    
    private final AwsS3Service awsS3Service;
    
    private final TeacherApplicationRepository teacherApplicationRepository;

    public UserService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       OTPService otpService,
                       AwsS3Service awsS3Service,
                       TeacherApplicationRepository teacherApplicationRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.otpService = otpService;
        this.awsS3Service = awsS3Service;
        this.teacherApplicationRepository = teacherApplicationRepository;
    }

    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    public List<User> findAllUsers() {
        return userRepository.findAll();
    }

    public boolean authenticate(String email, String password) {
        Optional<User> userOpt = findByEmail(email);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            // Kiểm tra user đã active chưa
            if (user.getIsActive() == null || !user.getIsActive()) {
                return false; // User chưa verify OTP
            }
            // Sử dụng PasswordEncoder để so sánh mật khẩu đã mã hóa
            return passwordEncoder.matches(password, user.getPassword());
        }
        return false;
    }
    
    /**
     * Đăng ký người dùng mới
     * Mật khẩu sẽ được mã hóa bằng BCryptPasswordEncoder trước khi lưu vào database
     * 
     * @param request Thông tin đăng ký từ client
     * @return User đã được tạo
     * @throws RuntimeException nếu email đã tồn tại
     */
    public User registerUser(RegisterRequest request) {
        // Kiểm tra email đã tồn tại chưa
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new RuntimeException(AppConstants.MSG_VALIDATION_EMAIL_EXISTS);
        }
        
        // Tạo User mới
        User user = new User();
        user.setEmail(request.getEmail());
        
        // MÃ HÓA MẬT KHẨU trước khi lưu - QUAN TRỌNG!
        String encodedPassword = passwordEncoder.encode(request.getPassword());
        user.setPassword(encodedPassword);
        
        user.setFullName(request.getFullName());
        user.setPhoneNumber(request.getPhoneNumber());
        user.setJapaneseLevel(request.getJapaneseLevel());
        user.setGender(request.getGender() != null ? request.getGender() : AppConstants.DEFAULT_GENDER);
        user.setRoleID(request.getRoleID() != null ? request.getRoleID() : AppConstants.ROLE_FREE_USER);
        user.setCreatedAt(LocalDateTime.now());
        user.setIsActive(false); // Chưa active, phải verify OTP trước
        user.setIsBan(false);
        
        // Lưu vào database
        return userRepository.save(user);
    }
    
    /**
     * Đăng ký người dùng mới và gửi OTP bất đồng bộ
     * Lưu user vào DB với isActive = false (chưa verify OTP)
     * User sẽ được kích hoạt (isActive = true) khi verify OTP thành công
     * Nếu email đang chờ verify (đã tồn tại nhưng chưa active), sẽ cập nhật thông tin và gửi lại OTP
     * 
     * @param request Thông tin đăng ký từ client
     * @param certificateFile File certificate (PDF) nếu đăng ký làm giáo viên
     * @throws RuntimeException nếu email đã tồn tại trong DB và đã active
     */
    @Transactional
    public void registerUserWithOTP(RegisterRequest request, MultipartFile certificateFile) {
        Optional<User> existingUserOpt = userRepository.findByEmail(request.getEmail());
        
        if (existingUserOpt.isPresent()) {
            User existingUser = existingUserOpt.get();
            // Nếu user đã active, không cho phép đăng ký lại
            if (existingUser.getIsActive() != null && existingUser.getIsActive()) {
                throw new RuntimeException(AppConstants.MSG_VALIDATION_EMAIL_EXISTS);
            }
            // Nếu user chưa active, cập nhật thông tin và gửi lại OTP
            // Mã hóa mật khẩu mới
            String encodedPassword = passwordEncoder.encode(request.getPassword());
            existingUser.setPassword(encodedPassword);
            existingUser.setFullName(request.getFullName());
            existingUser.setPhoneNumber(request.getPhoneNumber());
            existingUser.setJapaneseLevel(request.getJapaneseLevel());
            existingUser.setGender(request.getGender() != null ? request.getGender() : AppConstants.DEFAULT_GENDER);
            // ⭐ LUÔN set roleID=1 (FreeUser) - không phụ thuộc vào request.getRoleID()
            existingUser.setRoleID(AppConstants.ROLE_FREE_USER);
            existingUser.setCreatedAt(LocalDateTime.now()); // Cập nhật thời gian đăng ký
            existingUser.setIsActive(false); // Đảm bảo vẫn là false
            existingUser.setIsBan(false);
            User savedUser = userRepository.save(existingUser);
            
            // Nếu đăng ký làm giáo viên (request.getRoleID() == 3) và có certificate
            if (request.getRoleID() != null && request.getRoleID().equals(AppConstants.ROLE_TEACHER)) {
                if (certificateFile == null || certificateFile.isEmpty()) {
                    throw new IllegalArgumentException("Certificate is required for teacher registration");
                }
                try {
                    String certificateUrl = awsS3Service.uploadCertificate(certificateFile, savedUser.getUserID());
                    createTeacherApplication(savedUser, certificateUrl);
                } catch (IOException e) {
                    throw new RuntimeException("Failed to upload certificate", e);
                }
            }
        } else {
            // Tạo user mới với isActive = false
            User user = new User();
            user.setEmail(request.getEmail());
            
            // MÃ HÓA MẬT KHẨU trước khi lưu - QUAN TRỌNG!
            String encodedPassword = passwordEncoder.encode(request.getPassword());
            user.setPassword(encodedPassword);
            
            user.setFullName(request.getFullName());
            user.setPhoneNumber(request.getPhoneNumber());
            user.setJapaneseLevel(request.getJapaneseLevel());
            user.setGender(request.getGender() != null ? request.getGender() : AppConstants.DEFAULT_GENDER);
            // ⭐ LUÔN set roleID=1 (FreeUser) - không phụ thuộc vào request.getRoleID()
            user.setRoleID(AppConstants.ROLE_FREE_USER);
            user.setCreatedAt(LocalDateTime.now());
            user.setIsActive(false); // Chưa active, phải verify OTP trước
            user.setIsBan(false);
            
            // Lưu vào database
            User savedUser = userRepository.save(user);
            
            // Nếu đăng ký làm giáo viên (request.getRoleID() == 3) và có certificate
            if (request.getRoleID() != null && request.getRoleID().equals(AppConstants.ROLE_TEACHER)) {
                if (certificateFile == null || certificateFile.isEmpty()) {
                    throw new IllegalArgumentException("Certificate is required for teacher registration");
                }
                try {
                    String certificateUrl = awsS3Service.uploadCertificate(certificateFile, savedUser.getUserID());
                    createTeacherApplication(savedUser, certificateUrl);
                } catch (IOException e) {
                    throw new RuntimeException("Failed to upload certificate", e);
                }
            }
        }
        
        // Tạo và lưu OTP mới (gửi lại OTP)
        String otpCode = otpService.generateAndSaveOTP(request.getEmail());
        
        // Gửi email bất đồng bộ (không chặn request)
        otpService.sendOTPByEmailAsync(request.getEmail(), otpCode);
    }
    
    /**
     * Tạo TeacherApplication khi user đăng ký làm giáo viên
     * @param user User đã được lưu
     * @param certificateUrl URL của certificate đã upload lên S3
     */
    private void createTeacherApplication(User user, String certificateUrl) {
        TeacherApplication application = new TeacherApplication();
        application.setUser(user);
        application.setStatus(TeacherApplication.ApplicationStatus.PENDING);
        application.setCertificate(certificateUrl);
        application.setSubmittedAt(LocalDateTime.now());
        teacherApplicationRepository.save(application);
    }
    
    /**
     * Kích hoạt user sau khi verify OTP thành công
     * User đã được lưu vào DB với isActive = false, giờ chỉ cần set isActive = true
     * @param email Email của user
     * @return User đã được kích hoạt với isActive = true
     * @throws RuntimeException nếu không tìm thấy user hoặc user đã active
     */
    @Transactional(rollbackFor = Exception.class)
    public User createUserAfterOTPVerification(String email) {
        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            throw new RuntimeException("Không tìm thấy thông tin đăng ký cho email: " + email);
        }
        
        User user = userOpt.get();
        
        // Kiểm tra user đã active chưa (phòng trường hợp race condition)
        if (user.getIsActive() != null && user.getIsActive()) {
            throw new RuntimeException("Email đã được xác thực: " + email);
        }
        
        // Kích hoạt user
        user.setIsActive(true);
        user.setIsBan(false);
        
        // Lưu vào database
        return userRepository.save(user);
    }
    
    /**
     * Kiểm tra email có đang chờ verify OTP không (tồn tại trong DB nhưng chưa active)
     */
    public boolean hasPendingRegistration(String email) {
        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            // User tồn tại nhưng chưa active = đang chờ verify OTP
            return user.getIsActive() == null || !user.getIsActive();
        }
        return false;
    }
    
    /**
     * Kích hoạt user sau khi verify OTP thành công (cho trường hợp user đã tồn tại)
     * @param email Email của user cần kích hoạt
     * @return true nếu thành công, false nếu không tìm thấy user
     * @deprecated Sử dụng createUserAfterOTPVerification() cho đăng ký mới
     */
    @Deprecated
    public boolean activateUser(String email) {
        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            user.setIsActive(true);
            userRepository.save(user);
            return true;
        }
        return false;
    }
    
    /**
     * Kiểm tra user có active không
     */
    public boolean isUserActive(String email) {
        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isPresent()) {
            Boolean isActive = userOpt.get().getIsActive();
            return isActive != null && isActive;
        }
        return false;
    }

    /**
     * Đổi mật khẩu cho user theo email
     * Kiểm tra mật khẩu mới không được giống mật khẩu cũ
     * @param email Email của user
     * @param rawNewPassword Mật khẩu mới (chưa mã hóa)
     * @return true nếu thành công, false nếu user không tồn tại
     * @throws RuntimeException nếu mật khẩu mới giống mật khẩu cũ
     */
    @Transactional
    public boolean changePassword(String email, String rawNewPassword) {
        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            return false;
        }

        User user = userOpt.get();
        
        // Kiểm tra mật khẩu mới không được giống mật khẩu cũ
        if (passwordEncoder.matches(rawNewPassword, user.getPassword())) {
            throw new RuntimeException(AppConstants.MSG_FP_PASSWORD_SAME_AS_OLD);
        }

        String encoded = passwordEncoder.encode(rawNewPassword);
        int updated = userRepository.updatePasswordByEmail(email, encoded);
        return updated > 0;
    }

    /**
     * Đổi mật khẩu cho user đã đăng nhập (cần verify mật khẩu cũ)
     * @param email Email của user
     * @param oldPassword Mật khẩu cũ
     * @param newPassword Mật khẩu mới
     * @return true nếu thành công, false nếu mật khẩu cũ không đúng hoặc user không tồn tại
     */
    @Transactional
    public boolean changePasswordWithOldPassword(String email, String oldPassword, String newPassword) {
        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            return false;
        }

        User user = userOpt.get();
        
        // Verify mật khẩu cũ
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            return false;
        }

        // Kiểm tra mật khẩu mới không được giống mật khẩu cũ
        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            return false; // Mật khẩu mới giống mật khẩu cũ
        }

        // Mã hóa và cập nhật mật khẩu mới
        String encoded = passwordEncoder.encode(newPassword);
        int updated = userRepository.updatePasswordByEmail(email, encoded);
        return updated > 0;
    }

    public Page<UserManagementDTO> findUsersWithFilters(String search, String roleId, String status, Pageable pageable) {
        return userRepository.findUsersWithFilters(search, roleId, status, pageable);
    }

    @Transactional
    public boolean activateUser(Integer userId) {
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            user.setIsActive(true);
            user.setIsBan(false);
            userRepository.save(user);
            return true;
        }
        return false;
    }

    @Transactional
    public boolean blockUser(Integer userId) {
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            user.setIsBan(true);
            user.setIsActive(false); // Đặt isActive = false khi ban user
            userRepository.save(user);

            // Gửi email thông báo ban người dùng bất đồng bộ
            otpService.sendBanNotificationEmailAsync(user.getEmail());

            return true;
        }
        return false;
    }
}