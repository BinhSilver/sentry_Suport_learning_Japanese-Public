package com.mycompany.sentry.controller;

import com.mycompany.sentry.constant.AppConstants;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {

    /**
     * Hiển thị form đăng nhập
     * Spring Security sẽ tự động xử lý POST /login
     */
    @GetMapping("/login")
    public String showLoginForm(
            @RequestParam(value = "error", required = false) String error,
            @RequestParam(value = "logout", required = false) String logout,
            @RequestParam(value = "expired", required = false) String expired,
            Model model) {

        if (error != null) {
            model.addAttribute("errorMessage", AppConstants.MSG_AUTH_LOGIN_ERROR);
        }
        if (logout != null) {
            model.addAttribute("successMessage", AppConstants.MSG_AUTH_LOGOUT_SUCCESS);
        }
        if (expired != null) {
            model.addAttribute("warningMessage", AppConstants.MSG_AUTH_SESSION_EXPIRED);
        }

        return "Authentication/login";
    }
    
    /**
     * Hiển thị form đăng ký
     */
    @GetMapping("/signup")
    public String showRegisterForm(Model model) {
        return "Authentication/register";
    }

    /**
     * Hiển thị trang Quên mật khẩu
     */
    @GetMapping("/forgot-password")
    public String showForgotPasswordPage(Model model) {
        return "Authentication/forgot-password";
    }

    /**
     * Trang access denied
     * Hỗ trợ cả GET và POST vì Spring Security có thể forward request với bất kỳ method nào
     */
    @RequestMapping(value = "/access-denied", method = {RequestMethod.GET, RequestMethod.POST})
    public String accessDenied(Model model) {
        model.addAttribute("errorMessage", AppConstants.MSG_AUTH_ACCESS_DENIED);
        return "error/access-denied";
    }

    /**
     * Redirect đến Google OAuth login
     * Khi user click vào nút Google login, sẽ redirect đến đây
     */
    @GetMapping("/login-google")
    public String loginGoogle() {
        return "redirect:/oauth2/authorization/google";
    }

}