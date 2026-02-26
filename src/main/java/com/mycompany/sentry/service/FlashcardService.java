package com.mycompany.sentry.service;

import com.mycompany.sentry.dto.*;
import com.mycompany.sentry.entity.Flashcard;
import com.mycompany.sentry.entity.FlashcardItem;
import com.mycompany.sentry.entity.FlashcardUser;
import com.mycompany.sentry.entity.Lesson;
import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.repository.FlashcardItemRepository;
import com.mycompany.sentry.repository.FlashcardRepository;
import com.mycompany.sentry.repository.FlashcardUserRepository;
import com.mycompany.sentry.repository.LessonRepository;
import com.mycompany.sentry.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class FlashcardService {

    @Autowired
    private FlashcardRepository flashcardRepository;

    @Autowired
    private FlashcardItemRepository flashcardItemRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FlashcardUserRepository flashcardUserRepository;

    @Autowired
    private LessonRepository lessonRepository;

    @Transactional(readOnly = true)
    public List<FlashcardDTO> findAllByUser(Integer userID) {
        List<Flashcard> flashcards = flashcardRepository.findByUser_UserID(userID);
        return flashcards.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<FlashcardDTO> findAllByUserIncludingSaved(Integer userID) {
        User user = userRepository.findById(userID)
                .orElseThrow(() -> new RuntimeException("User không tồn tại"));

        // Lấy flashcard do user tạo
        List<Flashcard> ownedFlashcards = flashcardRepository.findByUser_UserID(userID);

        // Lấy flashcard đã lưu
        List<FlashcardUser> savedFlashcardUsers = flashcardUserRepository.findByUserId(userID);
        List<Flashcard> savedFlashcards = savedFlashcardUsers.stream()
                .map(FlashcardUser::getFlashcard)
                .collect(Collectors.toList());

        // Gộp tất cả flashcard (loại bỏ duplicate)
        List<Flashcard> allFlashcards = new java.util.ArrayList<>();
        allFlashcards.addAll(ownedFlashcards);
        allFlashcards.addAll(savedFlashcards);

        return allFlashcards.stream()
                .map(flashcard -> {
                    FlashcardDTO dto = this.convertToDTO(flashcard);
                    dto.setIsSaved(!ownedFlashcards.contains(flashcard));
                    return dto;
                })
                .collect(Collectors.toList());
    }

    @Transactional
    public boolean saveFlashcardForUser(Long flashcardId, Integer userId) {
        Flashcard flashcard = flashcardRepository.findById(flashcardId.intValue())
                .orElseThrow(() -> new RuntimeException("Flashcard không tồn tại"));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User không tồn tại"));

        // Kiểm tra điều kiện
        if (!flashcard.getIsPublic()) {
            throw new RuntimeException("Chỉ có thể lưu flashcard công khai");
        }

        if (flashcard.getUser().getUserID().equals(userId)) {
            throw new RuntimeException("Không thể lưu flashcard của chính mình");
        }

        if (flashcardUserRepository.existsByUserIdAndFlashcardId(userId, flashcard.getFlashcardID())) {
            throw new RuntimeException("Flashcard đã được lưu trước đó");
        }

        // Tạo record mới
        FlashcardUser flashcardUser = new FlashcardUser(user, flashcard);
        flashcardUserRepository.save(flashcardUser);
        return true;
    }

    @Transactional
    public boolean unsaveFlashcardForUser(Long flashcardId, Integer userId) {
        Flashcard flashcard = flashcardRepository.findById(flashcardId.intValue())
                .orElseThrow(() -> new RuntimeException("Flashcard không tồn tại"));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User không tồn tại"));

        // Kiểm tra xem có lưu chưa
        if (!flashcardUserRepository.existsByUserIdAndFlashcardId(userId, flashcard.getFlashcardID())) {
            throw new RuntimeException("Flashcard chưa được lưu, không thể xóa");
        }

        // Xóa record
        flashcardUserRepository.deleteByUserIdAndFlashcardId(userId, flashcard.getFlashcardID());
        return true;
    }

    @Transactional(readOnly = true)
    public List<FlashcardDTO> searchPublicFlashcards(String keyword) {
        List<Flashcard> flashcards = flashcardRepository.searchPublicByTitle(keyword);
        return flashcards.stream()
                .map(flashcard -> convertToDTO(flashcard, null)) // Không có user context
                .collect(Collectors.toList());
    }

    public List<FlashcardDTO> searchPublicFlashcards(String keyword, Integer userId) {
        List<Flashcard> flashcards = flashcardRepository.searchPublicByTitle(keyword);
        return flashcards.stream()
                .map(flashcard -> convertToDTO(flashcard, userId))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<FlashcardDTO> findPublicFlashcards() {
        List<Flashcard> flashcards = flashcardRepository.findByIsPublicTrueOrderByCreatedAtDesc();
        return flashcards.stream()
                .map(flashcard -> convertToDTO(flashcard, null)) // Không có user context
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<FlashcardDTO> findPublicFlashcards(Integer userId) {
        List<Flashcard> flashcards = flashcardRepository.findByIsPublicTrueOrderByCreatedAtDesc();
        return flashcards.stream()
                .map(flashcard -> convertToDTO(flashcard, userId))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Optional<FlashcardDTO> findById(Integer flashcardID) {
        return flashcardRepository.findByIdWithUserAndItems(flashcardID)
                .map(this::convertToDTO);
    }

    @Transactional(readOnly = true)
    public Optional<FlashcardDTO> findByIdForUser(Integer flashcardID, Integer userID) {
        Optional<Flashcard> flashcardOpt = flashcardRepository.findByIdWithUserAndItems(flashcardID);
        if (flashcardOpt.isEmpty()) {
            return Optional.empty();
        }
        Flashcard flashcard = flashcardOpt.get();
        // Chỉ cho phép xem nếu là public hoặc là của chính user đó
        if (flashcard.getIsPublic() || (flashcard.getUser() != null && flashcard.getUser().getUserID().equals(userID))) {
            return Optional.of(convertToDTO(flashcard));
        }
        return Optional.empty();
    }

    @Transactional
    public FlashcardDTO create(CreateFlashcardRequest request, Integer userID) {
        User user = userRepository.findById(userID)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        Flashcard flashcard = new Flashcard();
        flashcard.setUser(user);
        flashcard.setTitle(request.getTitle());
        flashcard.setDescription(request.getDescription());
        flashcard.setIsPublic(request.getIsPublic() != null ? request.getIsPublic() : false);
        flashcard.setCoverImage(request.getCoverImage());

        if (request.getLessonID() != null) {
            Lesson lesson = lessonRepository.findById(request.getLessonID())
                    .orElse(null);
            flashcard.setLesson(lesson);
        }

        flashcard = flashcardRepository.save(flashcard);

        // Tạo các items
        if (request.getItems() != null && !request.getItems().isEmpty()) {
            int orderIndex = 0;
            for (FlashcardItemDTO itemDTO : request.getItems()) {
                FlashcardItem item = new FlashcardItem();
                item.setFlashcard(flashcard);
                item.setFrontContent(itemDTO.getFrontContent());
                item.setBackContent(itemDTO.getBackContent());
                item.setFrontImage(itemDTO.getFrontImage());
                item.setBackImage(itemDTO.getBackImage());
                item.setNote(itemDTO.getNote());
                item.setOrderIndex(orderIndex++);
                
                if (itemDTO.getVocabID() != null) {
                    // Có thể load vocabulary nếu cần
                }
                
                flashcardItemRepository.save(item);
            }
        }

        return convertToDTO(flashcardRepository.findByIdWithUserAndItems(flashcard.getFlashcardID()).orElse(flashcard));
    }

    @Transactional
    public FlashcardDTO update(Integer flashcardID, UpdateFlashcardRequest request, Integer userID) {
        Flashcard flashcard = flashcardRepository.findById(flashcardID)
                .orElseThrow(() -> new IllegalArgumentException("Flashcard not found"));

        // Kiểm tra quyền sở hữu
        if (flashcard.getUser() == null || !flashcard.getUser().getUserID().equals(userID)) {
            throw new IllegalArgumentException("You don't have permission to update this flashcard");
        }

        flashcard.setTitle(request.getTitle());
        flashcard.setDescription(request.getDescription());
        if (request.getIsPublic() != null) {
            flashcard.setIsPublic(request.getIsPublic());
        }
        if (request.getCoverImage() != null) {
            flashcard.setCoverImage(request.getCoverImage());
        }

        if (request.getLessonID() != null) {
            Lesson lesson = lessonRepository.findById(request.getLessonID())
                    .orElse(null);
            flashcard.setLesson(lesson);
        }

        // Xóa các items cũ và tạo lại
        flashcardItemRepository.deleteByFlashcard(flashcard);

        if (request.getItems() != null && !request.getItems().isEmpty()) {
            int orderIndex = 0;
            for (FlashcardItemDTO itemDTO : request.getItems()) {
                FlashcardItem item = new FlashcardItem();
                item.setFlashcard(flashcard);
                item.setFrontContent(itemDTO.getFrontContent());
                item.setBackContent(itemDTO.getBackContent());
                item.setFrontImage(itemDTO.getFrontImage());
                item.setBackImage(itemDTO.getBackImage());
                item.setNote(itemDTO.getNote());
                item.setOrderIndex(orderIndex++);
                
                if (itemDTO.getVocabID() != null) {
                    // Có thể load vocabulary nếu cần
                }
                
                flashcardItemRepository.save(item);
            }
        }

        flashcard = flashcardRepository.save(flashcard);
        return convertToDTO(flashcardRepository.findByIdWithUserAndItems(flashcard.getFlashcardID()).orElse(flashcard));
    }

    @Transactional
    public void delete(Integer flashcardID, Integer userID) {
        Flashcard flashcard = flashcardRepository.findById(flashcardID)
                .orElseThrow(() -> new IllegalArgumentException("Flashcard not found"));

        // Kiểm tra quyền sở hữu
        if (flashcard.getUser() == null || !flashcard.getUser().getUserID().equals(userID)) {
            throw new IllegalArgumentException("You don't have permission to delete this flashcard");
        }

        flashcardRepository.delete(flashcard);
    }

    @Transactional(readOnly = true)
    public List<FlashcardDTO> searchPublic(String keyword) {
        List<Flashcard> flashcards = flashcardRepository.searchPublicByTitle(keyword);
        return flashcards.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<FlashcardDTO> searchByUser(Integer userID, String keyword) {
        List<Flashcard> flashcards = flashcardRepository.searchByUserAndTitle(userID, keyword);
        return flashcards.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    private FlashcardDTO convertToDTO(Flashcard flashcard) {
        return convertToDTO(flashcard, null);
    }

    private FlashcardDTO convertToDTO(Flashcard flashcard, Integer userId) {
        FlashcardDTO dto = new FlashcardDTO();
        dto.setFlashcardID(flashcard.getFlashcardID());
        dto.setTitle(flashcard.getTitle());
        dto.setDescription(flashcard.getDescription());
        dto.setIsPublic(flashcard.getIsPublic());
        dto.setCoverImage(flashcard.getCoverImage());
        dto.setCreatedAt(flashcard.getCreatedAt());
        dto.setUpdatedAt(flashcard.getUpdatedAt());

        if (flashcard.getUser() != null) {
            dto.setUserID(flashcard.getUser().getUserID());
            dto.setUserName(flashcard.getUser().getFullName());
        }

        if (flashcard.getLesson() != null) {
            dto.setLessonID(flashcard.getLesson().getLessonID());
            dto.setLessonTitle(flashcard.getLesson().getTitle());
        }

        if (flashcard.getItems() != null) {
            dto.setItemCount(flashcard.getItems().size());
            dto.setItems(flashcard.getItems().stream()
                    .map(this::convertItemToDTO)
                    .collect(Collectors.toList()));
        } else {
            dto.setItemCount(0);
        }

        // Set isSaved nếu có userId
        if (userId != null) {
            boolean isSaved = flashcardUserRepository.existsByUserIdAndFlashcardId(userId, flashcard.getFlashcardID());
            dto.setIsSaved(isSaved);
        }

        return dto;
    }

    private FlashcardItemDTO convertItemToDTO(FlashcardItem item) {
        FlashcardItemDTO dto = new FlashcardItemDTO();
        dto.setFlashcardItemID(item.getFlashcardItemID());
        dto.setFrontContent(item.getFrontContent());
        dto.setBackContent(item.getBackContent());
        dto.setFrontImage(item.getFrontImage());
        dto.setBackImage(item.getBackImage());
        dto.setNote(item.getNote());
        dto.setOrderIndex(item.getOrderIndex());

        if (item.getVocab() != null) {
            dto.setVocabID(item.getVocab().getVocabID());
        }

        return dto;
    }
}

