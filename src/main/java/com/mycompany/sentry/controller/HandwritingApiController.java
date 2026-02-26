package com.mycompany.sentry.controller;

import com.mycompany.sentry.dto.HandwritingCandidateDTO;
import com.mycompany.sentry.dto.HandwritingRecognitionRequest;
import com.mycompany.sentry.dto.HandwritingRecognitionResponse;
import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.security.CustomUserDetails;
import com.mycompany.sentry.service.HandwritingRecognitionService;
import com.mycompany.sentry.util.PremiumCheckUtil;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST API nhận dữ liệu nét viết và trả về gợi ý kanji.
 * ✅ Tính năng Premium: Chỉ premium users mới có thể sử dụng vẽ kanji.
 */
@RestController
@RequestMapping("/api/handwriting")
@CrossOrigin(origins = "*")
public class HandwritingApiController {

    private final HandwritingRecognitionService recognitionService;

    public HandwritingApiController(HandwritingRecognitionService recognitionService) {
        this.recognitionService = recognitionService;
    }

    @PostMapping("/recognize")
    public ResponseEntity<HandwritingRecognitionResponse> recognize(
            @Valid @RequestBody HandwritingRecognitionRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        // ✅ Real-time check: Kanji Drawing là tính năng Premium
        if (userDetails != null) {
            User user = userDetails.getUser();
            if (!PremiumCheckUtil.isPremiumValid(user)) {
                HandwritingRecognitionResponse errorResponse = new HandwritingRecognitionResponse();
                errorResponse.setError("Premium required for Kanji Drawing feature. Please upgrade to premium to use this feature.");
                return ResponseEntity.status(403).body(errorResponse);
            }
        } else {
            // Nếu chưa đăng nhập, yêu cầu premium
            HandwritingRecognitionResponse errorResponse = new HandwritingRecognitionResponse();
            errorResponse.setError("Please log in and upgrade to premium to use Kanji Drawing feature.");
            return ResponseEntity.status(401).body(errorResponse);
        }

        if (request.getStrokes() == null || request.getStrokes().isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(new HandwritingRecognitionResponse());
        }

        List<HandwritingCandidateDTO> candidates = recognitionService.recognize(request);
        HandwritingRecognitionResponse response = new HandwritingRecognitionResponse();
        response.setCandidates(candidates);

        return ResponseEntity.ok(response);
    }
}

