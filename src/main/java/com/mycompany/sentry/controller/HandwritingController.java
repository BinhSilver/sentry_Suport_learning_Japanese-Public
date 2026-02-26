package com.mycompany.sentry.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Trang cho phép người dùng vẽ kanji và tìm kiếm bằng nét viết.
 * Đã được tích hợp vào Dictionary Search, không còn sử dụng trang riêng.
 */
@Controller
@RequestMapping("/handwriting")
public class HandwritingController {

    @GetMapping("/draw")
    public String drawPage() {
        // Redirect to dictionary search where handwriting is now integrated
        return "redirect:/dictionary/search";
    }
}

