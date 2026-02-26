package com.mycompany.sentry.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/videocall")
public class VideoCallController {

    @GetMapping("")
    public String showVideoCallPage() {
        return "VideoCall/videocall";
    }
}
