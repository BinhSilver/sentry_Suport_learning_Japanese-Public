package com.mycompany.sentry.controller;

import com.mycompany.sentry.service.VideoCallService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/videocall")
@CrossOrigin(origins = "*")
public class VideoCallApiController {

    @Autowired
    private VideoCallService videoCallService;

    @GetMapping("/get-daily-token")
    public ResponseEntity<String> getDailyToken(
            @RequestParam String username,
            @RequestParam String password) {
        try {
            String token = videoCallService.generateDailyToken(username, password);
            if (token != null) {
                return ResponseEntity.ok(token);
            } else {
                return ResponseEntity.badRequest().body("Không thể tạo token");
            }
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Lỗi server: " + e.getMessage());
        }
    }

    @PostMapping("/create-room")
    public ResponseEntity<String> createRoom(@RequestParam String roomName) {
        try {
            String roomUrl = videoCallService.createRoom(roomName);
            if (roomUrl != null) {
                return ResponseEntity.ok(roomUrl);
            } else {
                return ResponseEntity.badRequest().body("Không thể tạo phòng");
            }
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Lỗi server: " + e.getMessage());
        }
    }
}
