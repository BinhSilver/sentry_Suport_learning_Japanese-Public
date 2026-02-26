package com.mycompany.sentry.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/meeting")
public class MeetingController {

    @GetMapping("")
    public String showMeetingPage(
            @RequestParam String roomUrl,
            @RequestParam String token,
            Model model) {

        model.addAttribute("roomUrl", roomUrl);
        model.addAttribute("token", token);

        return "VideoCall/meeting";
    }
}
