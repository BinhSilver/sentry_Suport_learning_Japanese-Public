package com.mycompany.sentry.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mycompany.sentry.dto.*;
import com.mycompany.sentry.security.CustomUserDetails;
import com.mycompany.sentry.service.AwsS3Service;
import com.mycompany.sentry.service.FlashcardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/flashcards")
public class FlashcardController {

    @Autowired
    private FlashcardService flashcardService;

    @Autowired
    private AwsS3Service awsS3Service;

    @Autowired
    private ObjectMapper objectMapper;

    // ==========================
    // VIEW ROUTES
    // ==========================

    @GetMapping
    public String list(Model model, @AuthenticationPrincipal CustomUserDetails userDetails) {
        if (userDetails != null) {
            List<FlashcardDTO> myFlashcards = flashcardService.findAllByUserIncludingSaved(userDetails.getUser().getUserID());
            model.addAttribute("myFlashcards", myFlashcards);
            model.addAttribute("currentUserId", userDetails.getUser().getUserID());
        }
        List<FlashcardDTO> publicFlashcards = flashcardService.findPublicFlashcards(
            userDetails != null ? userDetails.getUser().getUserID() : null
        );
        model.addAttribute("publicFlashcards", publicFlashcards);
        return "Flashcard/list";
    }

    @GetMapping("/create")
    public String createForm(Model model, @AuthenticationPrincipal CustomUserDetails userDetails) {
        if (userDetails == null) {
            return "redirect:/login";
        }
        model.addAttribute("flashcardRequest", new CreateFlashcardRequest());
        return "Flashcard/create";
    }

    @GetMapping("/{id}")
    public String view(@PathVariable Integer id, Model model, @AuthenticationPrincipal CustomUserDetails userDetails) {
        Integer userID = userDetails != null ? userDetails.getUser().getUserID() : null;
        FlashcardDTO flashcard = flashcardService.findByIdForUser(id, userID)
                .orElseThrow(() -> new IllegalArgumentException("Flashcard not found"));
        
        model.addAttribute("flashcard", flashcard);
        boolean isOwner = userID != null && flashcard.getUserID().equals(userID);
        model.addAttribute("isOwner", isOwner);
        return "Flashcard/view";
    }

    @GetMapping("/{id}/study")
    public String study(@PathVariable Integer id, Model model, @AuthenticationPrincipal CustomUserDetails userDetails) {
        Integer userID = userDetails != null ? userDetails.getUser().getUserID() : null;
        FlashcardDTO flashcard = flashcardService.findByIdForUser(id, userID)
                .orElseThrow(() -> new IllegalArgumentException("Flashcard not found"));
        
        model.addAttribute("flashcard", flashcard);
        return "Flashcard/study";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, Model model, @AuthenticationPrincipal CustomUserDetails userDetails) {
        if (userDetails == null) {
            return "redirect:/login";
        }
        
        FlashcardDTO flashcard = flashcardService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Flashcard not found"));
        
        // Kiểm tra quyền sở hữu
        if (!flashcard.getUserID().equals(userDetails.getUser().getUserID())) {
            return "redirect:/flashcards/" + id;
        }
        
        UpdateFlashcardRequest request = new UpdateFlashcardRequest();
        request.setTitle(flashcard.getTitle());
        request.setDescription(flashcard.getDescription());
        request.setIsPublic(flashcard.getIsPublic());
        request.setCoverImage(flashcard.getCoverImage());
        request.setLessonID(flashcard.getLessonID());
        request.setItems(flashcard.getItems());
        
        model.addAttribute("flashcardRequest", request);
        model.addAttribute("flashcardId", id);
        return "Flashcard/edit";
    }

    // ==========================
    // API ROUTES
    // ==========================

    @PostMapping(value = "/api/create", consumes = {"multipart/form-data"})
    @ResponseBody
    public ResponseEntity<ApiResponse<FlashcardDTO>> createApi(
            @RequestParam("data") String dataJson,
            @RequestParam(value = "coverImageFile", required = false) MultipartFile coverImageFile,
            @RequestParam(value = "itemImages", required = false) MultipartFile[] itemImages,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        if (userDetails == null) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("You must be logged in to create a flashcard"));
        }

        try {
            CreateFlashcardRequest request;
            Integer userId = userDetails.getUser().getUserID();

            // Parse request from FormData
            if (dataJson != null && !dataJson.isEmpty()) {
                request = objectMapper.readValue(dataJson, CreateFlashcardRequest.class);
            } else {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("Request data is required"));
            }

            // Upload cover image if provided
            if (coverImageFile != null && !coverImageFile.isEmpty()) {
                String coverImageUrl = awsS3Service.uploadFlashcardImage(coverImageFile, userId);
                request.setCoverImage(coverImageUrl);
            }

            // Upload item images if provided
            // Note: itemImages array should match the order of items in the request
            if (itemImages != null && request.getItems() != null) {
                int imageIndex = 0;
                for (int i = 0; i < request.getItems().size() && imageIndex < itemImages.length; i++) {
                    // Find next non-null image file
                    while (imageIndex < itemImages.length && 
                           (itemImages[imageIndex] == null || itemImages[imageIndex].isEmpty())) {
                        imageIndex++;
                    }
                    
                    if (imageIndex < itemImages.length) {
                        String imageUrl = awsS3Service.uploadFlashcardImage(itemImages[imageIndex], userId);
                        // Dùng 1 ảnh cho cả front và back
                        request.getItems().get(i).setFrontImage(imageUrl);
                        request.getItems().get(i).setBackImage(imageUrl);
                        imageIndex++;
                    }
                }
            }

            FlashcardDTO created = flashcardService.create(request, userId);
            return ResponseEntity.ok(ApiResponse.success("Flashcard created successfully", created));
        } catch (IOException e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Error uploading image: " + e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Error creating flashcard: " + e.getMessage()));
        }
    }

    @PostMapping("/api/upload-image")
    @ResponseBody
    public ResponseEntity<ApiResponse<String>> uploadImage(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        if (userDetails == null) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("You must be logged in to upload images"));
        }

        try {
            String imageUrl = awsS3Service.uploadFlashcardImage(file, userDetails.getUser().getUserID());
            return ResponseEntity.ok(ApiResponse.success("Image uploaded successfully", imageUrl));
        } catch (IOException e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Error uploading image: " + e.getMessage()));
        }
    }

    @PutMapping(value = "/api/{id}", consumes = {"multipart/form-data"})
    @ResponseBody
    public ResponseEntity<ApiResponse<FlashcardDTO>> updateApi(
            @PathVariable Integer id,
            @RequestParam("data") String dataJson,
            @RequestParam(value = "coverImageFile", required = false) MultipartFile coverImageFile,
            @RequestParam(value = "itemImages", required = false) MultipartFile[] itemImages,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        if (userDetails == null) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("You must be logged in to update a flashcard"));
        }

        try {
            UpdateFlashcardRequest request;
            Integer userId = userDetails.getUser().getUserID();

            // Parse request from FormData
            if (dataJson != null && !dataJson.isEmpty()) {
                request = objectMapper.readValue(dataJson, UpdateFlashcardRequest.class);
            } else {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("Request data is required"));
            }

            // Upload cover image if provided
            if (coverImageFile != null && !coverImageFile.isEmpty()) {
                String coverImageUrl = awsS3Service.uploadFlashcardImage(coverImageFile, userId);
                request.setCoverImage(coverImageUrl);
            }

            // Upload item images if provided
            // Note: itemImages array should match the order of items in the request
            if (itemImages != null && request.getItems() != null) {
                int imageIndex = 0;
                for (int i = 0; i < request.getItems().size() && imageIndex < itemImages.length; i++) {
                    // Find next non-null image file
                    while (imageIndex < itemImages.length && 
                           (itemImages[imageIndex] == null || itemImages[imageIndex].isEmpty())) {
                        imageIndex++;
                    }
                    
                    if (imageIndex < itemImages.length) {
                        String imageUrl = awsS3Service.uploadFlashcardImage(itemImages[imageIndex], userId);
                        // Dùng 1 ảnh cho cả front và back
                        request.getItems().get(i).setFrontImage(imageUrl);
                        request.getItems().get(i).setBackImage(imageUrl);
                        imageIndex++;
                    }
                }
            }

            FlashcardDTO updated = flashcardService.update(id, request, userId);
            return ResponseEntity.ok(ApiResponse.success("Flashcard updated successfully", updated));
        } catch (IOException e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Error uploading image: " + e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Error updating flashcard: " + e.getMessage()));
        }
    }

    @DeleteMapping("/api/{id}")
    @ResponseBody
    public ResponseEntity<ApiResponse<Void>> deleteApi(
            @PathVariable Integer id,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        if (userDetails == null) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("You must be logged in to delete a flashcard"));
        }

        try {
            flashcardService.delete(id, userDetails.getUser().getUserID());
            return ResponseEntity.ok(ApiResponse.success("Flashcard deleted successfully", null));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @GetMapping("/api/{id}")
    @ResponseBody
    public ResponseEntity<ApiResponse<FlashcardDTO>> getApi(
            @PathVariable Integer id,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Integer userID = userDetails != null ? userDetails.getUser().getUserID() : null;
        FlashcardDTO flashcard = flashcardService.findByIdForUser(id, userID)
                .orElse(null);
        
        if (flashcard == null) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Flashcard not found"));
        }
        
        return ResponseEntity.ok(ApiResponse.success(flashcard));
    }

    @GetMapping("/api/my")
    @ResponseBody
    public ResponseEntity<ApiResponse<List<FlashcardDTO>>> getMyFlashcards(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        if (userDetails == null) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("You must be logged in"));
        }

        List<FlashcardDTO> flashcards = flashcardService.findAllByUser(userDetails.getUser().getUserID());
        return ResponseEntity.ok(ApiResponse.success(flashcards));
    }

    @GetMapping("/api/public")
    @ResponseBody
    public ResponseEntity<ApiResponse<List<FlashcardDTO>>> getPublicFlashcards(@AuthenticationPrincipal CustomUserDetails userDetails) {
        List<FlashcardDTO> flashcards = flashcardService.findPublicFlashcards(
            userDetails != null ? userDetails.getUser().getUserID() : null
        );
        return ResponseEntity.ok(ApiResponse.success(flashcards));
    }

    @GetMapping("/api/search")
    @ResponseBody
    public ResponseEntity<ApiResponse<List<FlashcardDTO>>> search(
            @RequestParam String keyword,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        List<FlashcardDTO> results;
        if (userDetails != null) {
            results = flashcardService.searchByUser(userDetails.getUser().getUserID(), keyword);
        } else {
            results = flashcardService.searchPublic(keyword);
        }
        return ResponseEntity.ok(ApiResponse.success(results));
    }

    @PostMapping("/api/{flashcardId}/save")
    public ResponseEntity<?> saveFlashcard(@PathVariable Long flashcardId,
                                         @AuthenticationPrincipal CustomUserDetails userDetails) {
        try {
            if (userDetails == null) {
                return ResponseEntity.status(401).body(Map.of("success", false, "message", "Vui lòng đăng nhập"));
            }

            flashcardService.saveFlashcardForUser(flashcardId, userDetails.getUser().getUserID());
            return ResponseEntity.ok(Map.of("success", true, "message", "Đã lưu flashcard thành công"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    @PostMapping("/api/{flashcardId}/unsave")
    public ResponseEntity<?> unsaveFlashcard(@PathVariable Long flashcardId,
                                           @AuthenticationPrincipal CustomUserDetails userDetails) {
        try {
            if (userDetails == null) {
                return ResponseEntity.status(401).body(Map.of("success", false, "message", "Vui lòng đăng nhập"));
            }

            flashcardService.unsaveFlashcardForUser(flashcardId, userDetails.getUser().getUserID());
            return ResponseEntity.ok(Map.of("success", true, "message", "Đã xóa flashcard khỏi thư viện"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    @GetMapping("/api/search-public")
    public ResponseEntity<?> searchPublicFlashcards(@RequestParam String keyword,
                                                   @AuthenticationPrincipal CustomUserDetails userDetails) {
        try {
            List<FlashcardDTO> results = flashcardService.searchPublicFlashcards(keyword,
                userDetails != null ? userDetails.getUser().getUserID() : null);
            return ResponseEntity.ok(ApiResponse.success(results));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }
}

