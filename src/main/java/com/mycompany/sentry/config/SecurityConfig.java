package com.mycompany.sentry.config;

import com.mycompany.sentry.security.CustomOAuth2UserService;
import com.mycompany.sentry.security.CustomUserDetailsService;
import com.mycompany.sentry.security.JwtAuthenticationSuccessHandler;
import com.mycompany.sentry.security.JwtLogoutHandler;
import com.mycompany.sentry.security.OAuth2AuthenticationSuccessHandler;
import com.mycompany.sentry.filter.JwtAuthorizationFilter;
import org.springframework.http.HttpMethod;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
    
    @Autowired
    private CustomUserDetailsService userDetailsService;

    @Autowired
    private JwtAuthorizationFilter jwtAuthorizationFilter;

    @Autowired
    private JwtAuthenticationSuccessHandler jwtAuthenticationSuccessHandler;

    @Autowired
    private JwtLogoutHandler jwtLogoutHandler;

    @Autowired
    private CustomOAuth2UserService customOAuth2UserService;

    @Autowired
    private OAuth2AuthenticationSuccessHandler oauth2AuthenticationSuccessHandler;

    /**
     * Bean PasswordEncoder sử dụng BCrypt để mã hóa mật khẩu
     * BCrypt là thuật toán mã hóa mạnh mẽ và an toàn
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
    
    /**
     * DaoAuthenticationProvider kết nối UserDetailsService với PasswordEncoder
     * Đây là cách Spring Security xác thực user từ database
     */
    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    /**
     * AuthenticationManager quản lý quá trình xác thực
     * Cần thiết cho việc đăng nhập programmatically
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authenticationProvider(authenticationProvider())
                // Thêm JWT Authorization filter trước UsernamePasswordAuthenticationFilter
                .addFilterBefore(jwtAuthorizationFilter, UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        // Public endpoints - không cần đăng nhập
                        .requestMatchers(
                                "/",                            // Trang chủ PUBLIC
                                "/index",                       // Trang chủ PUBLIC
                                "/login",
                                "/logout",
                                "/signup",
                                "/forgot-password",
                                "/forgot-password/**",
                                "/register/**",
                                "/otp/**",
                                "/api/validation/**",
                                "/api/dictionary/**",
                                "/api/kanji/**",
                                "/dictionary/**",
                                "/kanji/**",
                                "/courses/searchCourse",
                                "/auth/**",
                                "/premium",                     // Trang xem premium plans - PUBLIC
                                "/payment/**",                  // Trang payment succes s/cancel - PUBLIC
                                "/css/**", "/js/**", "/image/**",
                                "/error"
                        ).permitAll()

                        // Courses view only for everyone; management only for TEACHER/ADMIN
                        .requestMatchers(HttpMethod.GET, "/courses").hasAnyRole("TEACHER", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/courses/view/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/courses/detail/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/courses/enroll/**").hasAnyRole("USER", "PREMIUM", "TEACHER", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/courses/unenroll/**").hasAnyRole("USER", "PREMIUM", "TEACHER", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/lessons/detail/**").authenticated()
                        .requestMatchers(HttpMethod.GET, "/courses/browse").permitAll()
                        .requestMatchers(
                                "/courses/add",
                                "/courses/*/edit",
                                "/courses/*/delete",
                                "/courses/*"
                        ).hasAnyRole("TEACHER", "ADMIN")

                        // Admin endpoints - chỉ admin mới truy cập được
                        .requestMatchers("/admin/**", "/Admin/**").hasRole("ADMIN")

                        // Teacher endpoints - teacher và admin
                        .requestMatchers("/teacher/**").hasAnyRole("TEACHER", "ADMIN")

                        // AI Call endpoints - cho phép authenticated users, controller sẽ kiểm tra role
                        .requestMatchers("/AI/aIcall").authenticated()
                        .requestMatchers("/api/ai/chat").permitAll()  // AI chat cho phép tất cả người dùng
                        .requestMatchers("/api/ai/generate-content").hasAnyRole("TEACHER", "ADMIN")  // AI generate content chỉ dành cho giáo viên
                        .requestMatchers("/api/ai/**").hasAnyRole("PREMIUM", "TEACHER", "ADMIN")

                        // Handwriting/Kanji Drawing API - yêu cầu authenticated, controller sẽ kiểm tra premium
                        .requestMatchers("/api/handwriting/**").authenticated()

                        // Payment API - yêu cầu đăng nhập để tạo payment link
                        .requestMatchers("/api/payment/create").authenticated()

                        // API endpoints - chỉ admin mới truy cập được
                        .requestMatchers("/admin-api/**").hasRole("ADMIN")

                        // Các endpoint cần bảo vệ - yêu cầu đăng nhập
                        .requestMatchers("/profile", "/profile/**", "/chat/**", "/videocall/**", "/flashcards/api/**").authenticated()
                        .requestMatchers(HttpMethod.GET, "/flashcards/**").permitAll()
                        
                        // Quiz endpoints - yêu cầu đăng nhập (controller sẽ kiểm tra quyền owner)
                        .requestMatchers("/quiz/**").authenticated()

                        // Các endpoint còn lại - cho phép truy cập
                        .anyRequest().permitAll()
                )

                // Cấu hình Form Login - Sử dụng JWT thay vì session
                .formLogin(login -> login
                        .loginPage("/login")                    // Trang đăng nhập custom
                        .loginProcessingUrl("/login")           // URL xử lý đăng nhập
                        .usernameParameter("email")             // Tên parameter cho username (ở đây là email)
                        .passwordParameter("password")          // Tên parameter cho password
                        .successHandler(jwtAuthenticationSuccessHandler) // Custom handler để tạo JWT
                        .failureUrl("/login?error=true")       // Redirect khi đăng nhập thất bại
                        .permitAll()
                )

                // Cấu hình OAuth2 Login - Sử dụng custom OAuth2 user service
                .oauth2Login(oauth2 -> oauth2
                        .loginPage("/login")
                        .userInfoEndpoint(userInfo -> userInfo
                                .userService(customOAuth2UserService)
                        )
                        .successHandler(oauth2AuthenticationSuccessHandler)
                        .failureUrl("/login?error=oauth2")
                )

                // Cấu hình Logout - Revoke JWT token
                .logout(logout -> logout
                        .logoutUrl("/logout")                   // URL để logout
                        .logoutSuccessUrl("/login?logout=true") // Redirect sau khi logout
                        .addLogoutHandler(jwtLogoutHandler)     // Custom handler để revoke token
                        .deleteCookies("JWT_TOKEN", "JSESSIONID") // Xóa JWT cookie và session cookie
                        .clearAuthentication(true)              // Clear authentication
                        .invalidateHttpSession(false)            // Không invalidate session vì đang dùng STATELESS
                        .permitAll()
                )

                // Cấu hình Session Management - STATELESS (không dùng session)
                .sessionManagement(session -> session
                        .sessionCreationPolicy(org.springframework.security.config.http.SessionCreationPolicy.STATELESS) // JWT không cần session
                )

                // Cấu hình CSRF - bật đầy đủ, nhưng bỏ qua cho các endpoint công khai cần POST không có token
                // Vì ứng dụng dùng STATELESS (JWT), CSRF token không hoạt động với session
                // Nên cần bỏ qua CSRF cho các endpoint đã có authentication check
                .csrf(csrf -> csrf
                        .ignoringRequestMatchers(
                                "/register/**",
                                "/forgot-password/**",
                                "/otp/**",
                                "/api/validation/**",
                                "/api/dictionary/**",
                                "/api/kanji/**",
                                "/api/handwriting/**",
                                "/auth/**",
                                "/api/ai/**",                 // Bỏ qua CSRF cho API AI
                                "/api/videocall/**",          // Bỏ qua CSRF cho API Video Call
                                "/api/chat/**",
                                "/api/progress/**",           // Bỏ qua CSRF cho API Progress tracking
                                "/logout",
                                "/courses/**",
                                "/teacher/**",                // Bỏ qua CSRF cho teacher endpoints (đã có authentication check)
                                "/api/quiz/**",             // Bỏ qua CSRF cho API quiz (sử dụng JWT)
                                "/quiz/**",                 // Bỏ qua CSRF cho quiz endpoints (đã có authentication check)
                                "/flashcards/api/**",        // Bỏ qua CSRF cho API flashcard
                                "/Admin/userManagement",      // Bỏ qua CSRF cho admin user management
                                "/Admin/userManagement/ajax", // Bỏ qua CSRF cho AJAX user management
                                "/Admin/courseManagement",    // Bỏ qua CSRF cho admin course management
                                "/Admin/teacherApplications/**", // Bỏ qua CSRF cho teacher applications management
                                "/Admin/deleteFeedback",      // Bỏ qua CSRF cho admin delete feedback
                                "/Admin/deleteFeedback/ajax", // Bỏ qua CSRF cho AJAX delete feedback
                                "/sale/**",                   // Bỏ qua CSRF cho sale management
                                "/api/payment/**",            // Bỏ qua CSRF cho payment API (webhook từ PayOS)
                                "/payment/**",                // Bỏ qua CSRF cho payment pages
                                "/api/feedback/**",           // Bỏ qua CSRF cho feedback API
                                "/admin-api/**",              // Bỏ qua CSRF cho API endpoints
                                "/profile/**"                 // Bỏ qua CSRF cho profile endpoints (đã có authentication check, dùng JWT STATELESS)
                        )
                )

                // Cấu hình Exception Handling
                .exceptionHandling(exception -> exception
                        .accessDeniedPage("/access-denied")     // Trang khi không có quyền truy cập
                );

                
        return http.build();
    }
}