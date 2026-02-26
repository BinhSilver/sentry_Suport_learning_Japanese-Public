-- 1. TẠO DATABASE
-- =========================
DROP DATABASE IF EXISTS Sentry;
CREATE DATABASE Sentry CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE Sentry;

-- Set charset để tránh lỗi phông chữ khi insert dữ liệu tiếng Việt
SET NAMES utf8mb4;
SET CHARACTER SET utf8mb4;
SET character_set_connection=utf8mb4;

-- =========================
-- 2. TẠO BẢNG CHÍNH
-- =========================

-- Bảng Roles
CREATE TABLE Roles (
    RoleID INT PRIMARY KEY,
    RoleName VARCHAR(50) UNIQUE NOT NULL
);

-- Bảng PremiumPlans
CREATE TABLE PremiumPlans (
    PlanID INT PRIMARY KEY AUTO_INCREMENT,
    PlanName VARCHAR(100),
    Price DECIMAL(10, 2),
    DurationInMonths INT,
    Description VARCHAR(255)
);

-- Bảng Users
CREATE TABLE Users (
    UserID INT PRIMARY KEY AUTO_INCREMENT,
    RoleID INT,
    Email VARCHAR(255) UNIQUE NOT NULL,
    Password VARCHAR(255),
    FullName VARCHAR(100),
    CreatedAt DATETIME DEFAULT CURRENT_TIMESTAMP,
    IsActive TINYINT(1) DEFAULT 1,
    IsBan TINYINT(1) DEFAULT 0,
    PhoneNumber VARCHAR(20),
    JapaneseLevel VARCHAR(50),
    Avatar TEXT,
    Gender VARCHAR(10) DEFAULT 'Khác',
    PremiumExpiredAt DATETIME NULL COMMENT 'Ngày hết hạn Premium: )',
    FOREIGN KEY (RoleID) REFERENCES Roles(RoleID),
    INDEX idx_premiumExpiredAt (PremiumExpiredAt)
);

-- Bảng TeacherApplications
CREATE TABLE TeacherApplications (
    ApplicationID INT PRIMARY KEY AUTO_INCREMENT,
    UserID INT NOT NULL,
    Status ENUM('PENDING', 'APPROVED', 'REJECTED') DEFAULT 'PENDING',
    Certificate VARCHAR(500) NOT NULL,
    SubmittedAt DATETIME DEFAULT CURRENT_TIMESTAMP,
    ReviewedAt DATETIME NULL,
    ReviewedBy INT NULL COMMENT 'Admin UserID',
    RejectionReason TEXT NULL,
    FOREIGN KEY (UserID) REFERENCES Users(UserID),
    FOREIGN KEY (ReviewedBy) REFERENCES Users(UserID),
    INDEX idx_status (Status),
    INDEX idx_userId (UserID),
    INDEX idx_submittedAt (SubmittedAt)
);

-- Bảng Payments
CREATE TABLE Payments (
    PaymentID INT PRIMARY KEY AUTO_INCREMENT,
    UserID INT NOT NULL,
    PlanID INT NOT NULL,
    PaymentDate DATETIME NULL,
    ResponseCode VARCHAR(20) NULL,
    Status VARCHAR(50),
    AmountPaid DECIMAL(10,2) NOT NULL DEFAULT 0,
    PlanNameSnapshot VARCHAR(100) NOT NULL DEFAULT '',
    DurationSnapshot INT NOT NULL DEFAULT 1,
    OrderCode BIGINT NULL,
    FOREIGN KEY (UserID) REFERENCES Users(UserID),
    FOREIGN KEY (PlanID) REFERENCES PremiumPlans(PlanID),
    INDEX idx_orderCode (OrderCode),
    INDEX idx_paymentDate (PaymentDate)
);

-- Bảng UserPremium đã được bỏ - sử dụng User.PremiumExpiredAt và Payments thay thế

-- Bảng Courses
CREATE TABLE Courses (
    CourseID INT PRIMARY KEY AUTO_INCREMENT,
    Title VARCHAR(255),
    Description TEXT,
    IsHidden TINYINT(1) DEFAULT 0,
    IsSuggested TINYINT(1) DEFAULT 0,
    CreatedAt DATETIME DEFAULT CURRENT_TIMESTAMP,
    CreatedBy INT NULL,
    imageUrl TEXT NULL,
    FOREIGN KEY (CreatedBy) REFERENCES Users(UserID)
);

-- Bảng Enrollment
CREATE TABLE Enrollment (
    EnrollmentID INT PRIMARY KEY AUTO_INCREMENT,
    UserID INT,
    CourseID INT,
    EnrolledAt DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (UserID) REFERENCES Users(UserID),
    FOREIGN KEY (CourseID) REFERENCES Courses(CourseID)
);

-- Bảng Lessons
CREATE TABLE Lessons (
    LessonID INT PRIMARY KEY AUTO_INCREMENT,
    CourseID INT,
    Title VARCHAR(255),
    Description VARCHAR(1000),
    IsHidden TINYINT(1) DEFAULT 0,
    StudyStatus INT DEFAULT 0,
    FileUrl TEXT,
    FileName VARCHAR(255),
    FileSize BIGINT,
    VideoUrl TEXT,
    FOREIGN KEY (CourseID) REFERENCES Courses(CourseID)
);

-- Bảng LessonMaterials
CREATE TABLE LessonMaterials (
    MaterialID INT PRIMARY KEY AUTO_INCREMENT,
    LessonID INT NOT NULL,
    MaterialType VARCHAR(50) NOT NULL,
    FilePath TEXT,
    FOREIGN KEY (LessonID) REFERENCES Lessons(LessonID)
);

-- Bảng Vocabulary
CREATE TABLE Vocabulary (
    VocabID INT PRIMARY KEY AUTO_INCREMENT,
    Word VARCHAR(100),
    Meaning VARCHAR(255),
    Reading VARCHAR(100),
    Example TEXT,
    LessonID INT,
    imagePath VARCHAR(255) DEFAULT NULL,
    FOREIGN KEY (LessonID) REFERENCES Lessons(LessonID)
);

-- Bảng Kanji
CREATE TABLE Kanji (
    KanjiID INT PRIMARY KEY AUTO_INCREMENT,
    KanjiChar VARCHAR(10),
    Onyomi VARCHAR(100),
    Kunyomi VARCHAR(100),
    Meaning VARCHAR(255),
    LessonID INT,
    FOREIGN KEY (LessonID) REFERENCES Lessons(LessonID)
);

-- Bảng Grammar
CREATE TABLE Grammar (
    GrammarID INT PRIMARY KEY AUTO_INCREMENT,
    LessonID INT,
    Title VARCHAR(255),
    Structure TEXT,
    Meaning VARCHAR(255),
    UsageText TEXT,
    Example TEXT,
    FOREIGN KEY (LessonID) REFERENCES Lessons(LessonID)
);

-- Bảng Flashcards
CREATE TABLE Flashcards (
    FlashcardID INT PRIMARY KEY AUTO_INCREMENT,
    UserID INT,
    Title VARCHAR(100),
    CreatedAt DATETIME DEFAULT CURRENT_TIMESTAMP,
    UpdatedAt DATETIME DEFAULT CURRENT_TIMESTAMP,
    IsPublic TINYINT(1) DEFAULT 0,
    Description VARCHAR(500),
    CoverImage VARCHAR(500),
    LessonID INT NULL,
    FOREIGN KEY (LessonID) REFERENCES Lessons(LessonID)
);

-- Bảng FlashcardItems
CREATE TABLE FlashcardItems (
    FlashcardItemID INT PRIMARY KEY AUTO_INCREMENT,
    FlashcardID INT,
    VocabID INT NULL,
    Note VARCHAR(255),
    FrontContent VARCHAR(500),
    BackContent VARCHAR(500),
    FrontImage VARCHAR(500),
    BackImage VARCHAR(500),
    OrderIndex INT DEFAULT 0,
    FOREIGN KEY (FlashcardID) REFERENCES Flashcards(FlashcardID),
    FOREIGN KEY (VocabID) REFERENCES Vocabulary(VocabID)
);

-- Bảng Quizzes
CREATE TABLE Quizzes (
    QuizID INT PRIMARY KEY AUTO_INCREMENT,
    LessonID INT,
    Title VARCHAR(255),
    FOREIGN KEY (LessonID) REFERENCES Lessons(LessonID)
);

-- Bảng Questions
CREATE TABLE Questions (
    QuestionID INT PRIMARY KEY AUTO_INCREMENT,
    QuizID INT NULL,
    QuestionText TEXT,
    TimeLimit INT DEFAULT 30,
    FOREIGN KEY (QuizID) REFERENCES Quizzes(QuizID)
);

-- Bảng Answers
CREATE TABLE Answers (
    AnswerID INT PRIMARY KEY AUTO_INCREMENT,
    QuestionID INT,
    AnswerText TEXT,
    IsCorrect TINYINT(1),
    AnswerNumber INT,
    FOREIGN KEY (QuestionID) REFERENCES Questions(QuestionID)
);

-- Bảng UserAnswer
CREATE TABLE UserAnswer (
    ResultID INT PRIMARY KEY AUTO_INCREMENT,
    UserID INT,
    QuestionID INT,
    UserAnswer TEXT,
    TakenAt DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (QuestionID) REFERENCES Questions(QuestionID)
);

-- Bảng Conversations
CREATE TABLE Conversations (
    ConversationID INT PRIMARY KEY AUTO_INCREMENT,
    User1ID INT NOT NULL,
    User2ID INT NOT NULL,
    CreatedAt DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (User1ID) REFERENCES Users(UserID),
    FOREIGN KEY (User2ID) REFERENCES Users(UserID)
);

-- Bảng Messages
CREATE TABLE Messages (
    MessageID INT PRIMARY KEY AUTO_INCREMENT,
    ConversationID INT NOT NULL,
    SenderID INT NOT NULL,
    Content TEXT NOT NULL,
    Type VARCHAR(50) NOT NULL,
    IsRead TINYINT(1) DEFAULT 0,
    IsRecall TINYINT(1) DEFAULT 0,
    SentAt DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (ConversationID) REFERENCES Conversations(ConversationID),
    FOREIGN KEY (SenderID) REFERENCES Users(UserID)
);

-- Bảng Blocks
CREATE TABLE Blocks (
    BlockerID INT NOT NULL,
    BlockedID INT NOT NULL,
    CreatedAt DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (BlockerID, BlockedID),
    FOREIGN KEY (BlockerID) REFERENCES Users(UserID),
    FOREIGN KEY (BlockedID) REFERENCES Users(UserID)
);

-- Bảng LessonVocabulary
CREATE TABLE LessonVocabulary (
    LessonID INT NOT NULL,
    VocabID INT NOT NULL,
    PRIMARY KEY (LessonID, VocabID),
    FOREIGN KEY (LessonID) REFERENCES Lessons(LessonID),
    FOREIGN KEY (VocabID) REFERENCES Vocabulary(VocabID)
);

-- Bảng Feedbacks
CREATE TABLE Feedbacks (
    FeedbackID INT PRIMARY KEY AUTO_INCREMENT,
    UserID INT NOT NULL,
    CourseID INT NOT NULL,
    Content TEXT,
    CreatedAt DATETIME DEFAULT CURRENT_TIMESTAMP,
    UpdatedAt DATETIME NULL,
    Rating INT CHECK (Rating BETWEEN 1 AND 5) NOT NULL DEFAULT 5,
    FOREIGN KEY (UserID) REFERENCES Users(UserID) ON DELETE CASCADE,
    FOREIGN KEY (CourseID) REFERENCES Courses(CourseID) ON DELETE CASCADE
);

-- Bảng FeedbackVotes
CREATE TABLE FeedbackVotes (
    VoteID INT PRIMARY KEY AUTO_INCREMENT,
    FeedbackID INT,
    UserID INT,
    VoteType INT CHECK (VoteType IN (1, -1)),
    FOREIGN KEY (FeedbackID) REFERENCES Feedbacks(FeedbackID)
);

-- Bảng CourseRatings
CREATE TABLE CourseRatings (
    RatingID INT PRIMARY KEY AUTO_INCREMENT,
    UserID INT,
    CourseID INT,
    Rating INT CHECK (Rating BETWEEN 1 AND 5),
    Comment TEXT,
    RatedAt DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (CourseID) REFERENCES Courses(CourseID)
);

-- Bảng Progress
CREATE TABLE Progress (
    ProgressID INT PRIMARY KEY AUTO_INCREMENT,
    UserID INT,
    CourseID INT,
    LessonID INT,
    CompletionPercent INT CHECK (CompletionPercent BETWEEN 0 AND 100),
    FOREIGN KEY (CourseID) REFERENCES Courses(CourseID),
    FOREIGN KEY (LessonID) REFERENCES Lessons(LessonID)
);

-- Bảng UserToken
CREATE TABLE UserToken (
    AccessTokenID INT PRIMARY KEY AUTO_INCREMENT,
    UserID INT,
    Token TEXT NOT NULL,
    RefreshID VARCHAR(255),
    DeviceID VARCHAR(255),
    IPAddress VARCHAR(50),
    ExpiresAt DATETIME,
    IsRevoked TINYINT(1) DEFAULT 0,
    FOREIGN KEY (UserID) REFERENCES Users(UserID)
);


-- Bảng GoogleToken
CREATE TABLE GoogleToken (
    GGID INT PRIMARY KEY AUTO_INCREMENT,
    UserID INT,
    FOREIGN KEY (UserID) REFERENCES Users(UserID)
);

-- Bảng OTP (xác thực email khi đăng ký)
CREATE TABLE OTP (
    otpID INT PRIMARY KEY AUTO_INCREMENT,
    Email VARCHAR(255) NOT NULL,
    Code VARCHAR(6) NOT NULL,
    ExpiresAt DATETIME NOT NULL,
    IsUsed TINYINT(1) DEFAULT 0,
    CreatedAt DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_email_expires (Email, ExpiresAt, IsUsed)
);
    
CREATE TABLE `ForgotPassword` (
	`id` INT NOT NULL AUTO_INCREMENT,
	`user_id` INT NOT NULL,
	`otp` VARCHAR(6) NOT NULL,
	`expiration_time` DATETIME NOT NULL,
	`created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
	PRIMARY KEY (`id`),
	UNIQUE KEY `uk_forgotpassword_user` (`user_id`),
	CONSTRAINT `fk_fp_user`
    FOREIGN KEY (`user_id`) REFERENCES `Users`(`userID`)
    ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
-- Tạo bảng flashcard_user để lưu flashcard đã lưu của user
CREATE TABLE flashcard_user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    flashcard_id INT NOT NULL,
    saved_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (user_id) REFERENCES Users(userID) ON DELETE CASCADE,
    FOREIGN KEY (flashcard_id) REFERENCES Flashcards(flashcardID) ON DELETE CASCADE,
    UNIQUE KEY unique_user_flashcard (user_id, flashcard_id),

    INDEX idx_user_id (user_id),
    INDEX idx_flashcard_id (flashcard_id),
    INDEX idx_saved_at (saved_at)
);

-- ==========================================
-- 1. INSERT DỮ LIỆU MẪU CHO Roles
-- Đảm bảo charset UTF-8 trước khi insert dữ liệu tiếng Việt
-- ==========================================
SET NAMES utf8mb4;
SET CHARACTER SET utf8mb4;
SET character_set_connection=utf8mb4;
INSERT INTO Roles (RoleID, RoleName) VALUES
(1, 'FreeUser'),
(2, 'PremiumUser'),
(3, 'Teacher'),
(4, 'Admin');

-- ==========================================
-- 2. INSERT DỮ LIỆU MẪU CHO PremiumPlans
-- ==========================================
INSERT INTO PremiumPlans (PlanName, Price, DurationInMonths, Description)
VALUES
('Basic', 99000, 1, 'Gói cơ bản 1 tháng'),
('Pro', 249000, 3, 'Gói 3 tháng với nhiều ưu đãi'),
('Ultimate', 899000, 12, 'Gói cao cấp 1 năm, full tính năng');

-- ==========================================
-- 3. INSERT DỮ LIỆU MẪU CHO Users
-- ==========================================
INSERT INTO Users (RoleID, Email, Password, FullName, PhoneNumber, JapaneseLevel, Gender)
VALUES
(4, 'huyphw2@gmail.com', '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri', 'Huy Phan', '0909009009', 'N2', 'Nam'), -- Admin
(3, 'huy@gmail.com', '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri', 'Nguyễn Văn A', '0901111111', 'N5', 'Nam'),
(1, 'user2@gmail.com', 'user123', 'Trần Thị B', '0902222222', 'N4', 'Nữ'),
(3, 'teacher1@gmail.com', 'teach123', 'Cô Sakura', '0903333333', 'N1', 'Nữ');

-- ==========================================
-- 5. INSERT DỮ LIỆU MẪU CHO Courses
-- ==========================================
INSERT INTO Courses (Title, Description, CreatedBy, imageUrl)
VALUES
(' Tiếng Nhật Cơ Bản N5', 'Khóa học nhập môn tiếng Nhật cho người mới bắt đầu', 4, '/images/course1.jpg'),
('Ngữ pháp N4', 'Tổng hợp ngữ pháp N4 quan trọng', 4, '/images/course2.jpg'),
('Từ vựng JLPT N3', 'Mở rộng vốn từ vựng tiếng Nhật N3', 4, '/images/course3.jpg');

-- ==========================================
-- 6. INSERT DỮ LIỆU MẪU CHO Lessons
-- ==========================================
INSERT INTO Lessons (CourseID, Title, Description)
VALUES
(1, 'Bài 1: Giới thiệu bản thân', 'Học cách giới thiệu bản thân bằng tiếng Nhật'),
(1, 'Bài 2: Chào hỏi và giao tiếp cơ bản', 'Học các mẫu câu chào hỏi trong giao tiếp hàng ngày'),
(2, 'Bài 1: 〜ながら', 'Cấu trúc chỉ hai hành động diễn ra đồng thời'),
(3, 'Bài 1: Từ vựng chủ đề Gia đình', 'Các từ vựng cơ bản về gia đình trong tiếng Nhật');

-- ==========================================
-- 7. INSERT DỮ LIỆU MẪU CHO Vocabulary
-- ==========================================
INSERT INTO Vocabulary (Word, Meaning, Reading, Example, LessonID)
VALUES
('わたし', 'Tôi', 'watashi', 'わたしは　フイ　です。', 1),
('せんせい', 'Giáo viên', 'sensei', 'あの　ひとは　せんせい　です。', 1),
('おはよう', 'Chào buổi sáng', 'ohayou', 'おはようございます。', 2),
('かぞく', 'Gia đình', 'kazoku', 'わたしの　かぞくは　4にん　です。', 4);

-- ==========================================
-- 8. INSERT DỮ LIỆU MẪU CHO Quizzes
-- ==========================================
INSERT INTO Quizzes (LessonID, Title)
VALUES
(1, 'Quiz: Giới thiệu bản thân'),
(2, 'Quiz: Chào hỏi cơ bản');

-- ==========================================
-- 9. INSERT DỮ LIỆU MẪU CHO Questions & Answers
-- ==========================================
INSERT INTO Questions (QuizID, QuestionText, TimeLimit)
VALUES
(1, 'Từ "わたし" có nghĩa là gì?', 30),
(2, 'Câu chào "おはようございます" dùng khi nào?', 30);

INSERT INTO Answers (QuestionID, AnswerText, IsCorrect, AnswerNumber)
VALUES
(1, 'Tôi', 1, 1),
(1, 'Bạn', 0, 2),
(1, 'Anh ấy', 0, 3),
(1, 'Chúng ta', 0, 4),
(2, 'Buổi sáng', 1, 1),
(2, 'Buổi trưa', 0, 2),
(2, 'Buổi tối', 0, 3),
(2, 'Khi đi ngủ', 0, 4);

-- ==========================================
-- 10. INSERT DỮ LIỆU MẪU CHO Feedbacks
-- ==========================================
INSERT INTO Feedbacks (UserID, CourseID, Content, Rating)
VALUES
(2, 1, 'Khóa học rất dễ hiểu và phù hợp với người mới.', 5),
(3, 2, 'Giảng viên giải thích cặn kẽ, dễ học.', 4);

-- ==========================================
-- 11. INSERT DỮ LIỆU MẪU CHO Enrollment
-- ==========================================
INSERT INTO Enrollment (UserID, CourseID)
VALUES
(2, 1),
(3, 2);

-- ==========================================
-- 12. INSERT DỮ LIỆU MẪU CHO Premium
-- ==========================================
-- Lưu ý: UserPremium đã được bỏ, sử dụng User.PremiumExpiredAt và Payments thay thế
INSERT INTO Payments (UserID, PlanID, PaymentDate, Status, AmountPaid, PlanNameSnapshot, DurationSnapshot) VALUES
(1, 1, '2024-01-10 09:15:00', 'COMPLETED', 99000, 'Basic', 1),
(2, 2, '2024-02-05 14:20:00', 'COMPLETED', 249000, 'Pro', 3),
(3, 3, '2024-02-28 20:45:00', 'COMPLETED', 899000, 'Ultimate', 12),
(4, 2, '2024-03-12 08:05:00', 'FAILED', 249000, 'Pro', 3),      -- sẽ bị loại khi tính doanh thu
(4, 2, '2024-04-03 11:10:00', 'COMPLETED', 249000, 'Pro', 3),
(1, 3, '2024-05-21 18:30:00', 'COMPLETED', 899000, 'Ultimate', 12),
(3, 1, '2024-05-30 07:50:00', 'COMPLETED', 99000, 'Basic', 1),
(2, 2, '2024-06-15 16:05:00', 'COMPLETED', 249000, 'Pro', 3);

-- Cập nhật PremiumExpiredAt cho các user đã thanh toán thành công
-- User 1: Thanh toán 2024-01-10, gói 1 tháng -> hết hạn 2024-02-10
UPDATE Users SET PremiumExpiredAt = '2024-02-10 09:15:00', RoleID = 2 WHERE UserID = 1;
-- User 1: Thanh toán lại 2024-05-21, gói 12 tháng -> hết hạn 2025-05-21 (ghi đè)
UPDATE Users SET PremiumExpiredAt = '2025-05-21 18:30:00', RoleID = 2 WHERE UserID = 1;

-- User 2: Thanh toán 2024-02-05, gói 3 tháng -> hết hạn 2024-05-05
UPDATE Users SET PremiumExpiredAt = '2024-05-05 14:20:00', RoleID = 2 WHERE UserID = 2;
-- User 2: Thanh toán lại 2024-06-15, gói 3 tháng -> hết hạn 2024-09-15 (ghi đè)
UPDATE Users SET PremiumExpiredAt = '2024-09-15 16:05:00', RoleID = 2 WHERE UserID = 2;

-- User 3: Thanh toán 2024-02-28, gói 12 tháng -> hết hạn 2025-02-28
UPDATE Users SET PremiumExpiredAt = '2025-02-28 20:45:00', RoleID = 2 WHERE UserID = 3;
-- User 3: Thanh toán lại 2024-05-30, gói 1 tháng -> hết hạn 2024-06-30 (ghi đè)
UPDATE Users SET PremiumExpiredAt = '2024-06-30 07:50:00', RoleID = 2 WHERE UserID = 3;

-- User 4: Thanh toán 2024-04-03, gói 3 tháng -> hết hạn 2024-07-03
UPDATE Users SET PremiumExpiredAt = '2024-07-03 11:10:00', RoleID = 2 WHERE UserID = 4;

-- Người dùng đăng ký rải đều 6 tháng đầu 2025
INSERT INTO Users (RoleID, Email, Password, FullName, PhoneNumber, JapaneseLevel, Gender, CreatedAt)
VALUES
(1, 'user.jan@example.com',  '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri',
 'Người Dùng Tháng 1', '0904000001', 'N5', 'Nam', '2025-01-15 09:00:00'),
(2, 'user.jan2@example.com', '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri',
 'Premium Tháng 1', '0904000002', 'N4', 'Nữ', '2025-01-28 21:10:00'),

(1, 'user.feb@example.com',  '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri',
 'Người Dùng Tháng 2', '0904000003', 'N5', 'Nam', '2025-02-05 10:20:00'),
(3, 'teacher.feb@example.com', '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri',
 'Giáo Viên Tháng 2', '0904000004', 'N2', 'Nữ', '2025-02-18 19:30:00'),

(1, 'user.mar@example.com',  '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri',
 'Người Dùng Tháng 3', '0904000005', 'N5', 'Nam', '2025-03-09 08:45:00'),
(2, 'premium.mar@example.com', '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri',
 'Premium Tháng 3', '0904000006', 'N4', 'Nữ', '2025-03-22 17:05:00'),

(1, 'user.apr@example.com',  '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri',
 'Người Dùng Tháng 4', '0904000007', 'N5', 'Nam', '2025-04-04 11:15:00'),
(3, 'teacher.apr@example.com', '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri',
 'Giáo Viên Tháng 4', '0904000008', 'N3', 'Nữ', '2025-04-25 20:40:00'),

(1, 'user.may@example.com',  '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri',
 'Người Dùng Tháng 5', '0904000009', 'N5', 'Nam', '2025-05-02 07:55:00'),
(2, 'premium.may@example.com', '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri',
 'Premium Tháng 5', '0904000010', 'N3', 'Nữ', '2025-05-19 13:25:00'),

(1, 'user.jun@example.com',  '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri',
 'Người Dùng Tháng 6', '0904000011', 'N5', 'Nam', '2025-06-11 10:10:00'),
(4, 'admin.jun@example.com', '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri',
 'Admin Tháng 6', '0904000012', 'N1', 'Nữ', '2025-06-27 23:00:00');

 -- Script thêm dữ liệu mẫu để test chức năng browse courses với sort
-- Chạy sau khi import sentrymysql.sql

USE Sentry;
-- Đảm bảo charset UTF-8 trước khi insert dữ liệu tiếng Việt
SET NAMES utf8mb4;
SET CHARACTER SET utf8mb4;
SET character_set_connection=utf8mb4;

-- Thêm nhiều users để tạo enrollments và feedbacks đa dạng
INSERT INTO Users (RoleID, Email, Password, FullName, PhoneNumber, JapaneseLevel, Gender, CreatedAt) VALUES
(1, 'student01@test.com', '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri', 'Nguyễn Văn An', '0901000001', 'N5', 'Nam', '2025-01-01 08:00:00'),
(1, 'student02@test.com', '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri', 'Trần Thị Bình', '0901000002', 'N4', 'Nữ', '2025-01-02 09:00:00'),
(1, 'student03@test.com', '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri', 'Lê Văn Cường', '0901000003', 'N4', 'Nam', '2025-01-03 10:00:00'),
(1, 'student04@test.com', '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri', 'Phạm Thị Dung', '0901000004', 'N3', 'Nữ', '2025-01-04 11:00:00'),
(1, 'student05@test.com', '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri', 'Hoàng Văn Em', '0901000005', 'N3', 'Nam', '2025-01-05 12:00:00'),
(1, 'student06@test.com', '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri', 'Đỗ Thị Linh', '0901000006', 'N2', 'Nữ', '2025-01-06 13:00:00'),
(1, 'student07@test.com', '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri', 'Vũ Văn Giang', '0901000007', 'N2', 'Nam', '2025-01-07 14:00:00'),
(1, 'student08@test.com', '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri', 'Bùi Thị Hoa', '0901000008', 'N1', 'Nữ', '2025-01-08 15:00:00'),
(1, 'student09@test.com', '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri', 'Ngô Văn Khanh', '0901000009', 'N1', 'Nam', '2025-01-09 16:00:00'),
(1, 'student10@test.com', '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri', 'Mai Thị Lan', '0901000010', 'N5', 'Nữ', '2025-01-10 17:00:00'),
(1, 'student11@test.com', '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri', 'Trịnh Văn Minh', '0901000011', 'N4', 'Nam', '2025-01-11 18:00:00'),
(1, 'student12@test.com', '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri', 'Lý Thị Nhung', '0901000012', 'N3', 'Nữ', '2025-01-12 19:00:00'),
(1, 'student13@test.com', '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri', 'Đinh Văn Phong', '0901000013', 'N2', 'Nam', '2025-01-13 20:00:00'),
(1, 'student14@test.com', '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri', 'Phan Thị Quyen', '0901000014', 'N1', 'Nữ', '2025-01-14 21:00:00'),
(1, 'student15@test.com', '$2a$10$FtX1Fh69aAd/royyu8aKKuEi.1RssbRLPqbCpWS/6iJW49WyF9dri', 'Tạ Văn Son', '0901000015', 'N5', 'Nam', '2025-01-15 22:00:00');

-- Thêm courses với ngày tạo khác nhau
INSERT INTO Courses (Title, Description, CreatedBy, imageUrl, CreatedAt, IsHidden, IsSuggested) VALUES
('Tiếng Nhật N5 - Cơ bản', 'Khóa học nền tảng cho người mới bắt đầu học tiếng Nhật JLPT N5', 4, 'https://sentry-ojt.s3.ap-southeast-1.amazonaws.com/course/n5-basic.jpg', '2025-01-15 10:00:00', 0, 1),
('Ngữ pháp JLPT N4', 'Hệ thống ngữ pháp N4 đầy đủ với ví dụ thực tế', 4, 'https://sentry-ojt.s3.ap-southeast-1.amazonaws.com/course/n4-grammar.jpg', '2025-01-20 14:30:00', 0, 0),
('Từ vựng JLPT N3', 'Mở rộng vốn từ vựng N3 với 1500 từ vựng thiết yếu', 4, 'https://sentry-ojt.s3.ap-southeast-1.amazonaws.com/course/n3-vocab.jpg', '2025-02-01 09:15:00', 0, 1),
('Kanji JLPT N4', '150 kanji N4 với cách viết và cách đọc chi tiết', 4, 'https://sentry-ojt.s3.ap-southeast-1.amazonaws.com/course/n4-kanji.jpg', '2025-02-10 16:45:00', 0, 0),
('Tiếng Nhật hội thoại', 'Khóa học hội thoại thực tế cho du lịch và công việc', 4, 'https://sentry-ojt.s3.ap-southeast-1.amazonaws.com/course/conversation.jpg', '2025-03-01 13:10:00', 0, 1);

-- Thêm enrollments - Course 4 (N5 Basic) có nhiều học sinh nhất
INSERT INTO Enrollment (UserID, CourseID, EnrolledAt) VALUES
(1, 4, '2025-01-16 10:00:00'), (2, 4, '2025-01-17 11:00:00'), (5, 4, '2025-01-18 12:00:00'),
(6, 4, '2025-01-19 13:00:00'), (7, 4, '2025-01-20 14:00:00'), (8, 4, '2025-01-21 15:00:00'),
(9, 4, '2025-01-22 16:00:00'), (10, 4, '2025-01-23 17:00:00'), (11, 4, '2025-01-24 18:00:00'),
(12, 4, '2025-01-25 19:00:00'), (13, 4, '2025-01-26 20:00:00'), (14, 4, '2025-01-27 21:00:00'),
(15, 4, '2025-01-28 22:00:00'), (16, 4, '2025-01-29 23:00:00'), (17, 4, '2025-01-30 08:00:00');

-- Course 7 (Conversation) có 11 học sinh
INSERT INTO Enrollment (UserID, CourseID, EnrolledAt) VALUES
(1, 7, '2025-03-02 10:00:00'), (2, 7, '2025-03-03 11:00:00'), (5, 7, '2025-03-04 12:00:00'),
(6, 7, '2025-03-05 13:00:00'), (7, 7, '2025-03-06 14:00:00'), (8, 7, '2025-03-07 15:00:00'),
(9, 7, '2025-03-08 16:00:00'), (10, 7, '2025-03-09 17:00:00'), (11, 7, '2025-03-10 18:00:00'),
(12, 7, '2025-03-11 19:00:00'), (13, 7, '2025-03-12 20:00:00');

-- Course 6 (N3 Kanji) có 10 học sinh
INSERT INTO Enrollment (UserID, CourseID, EnrolledAt) VALUES
(1, 6, '2025-03-21 10:00:00'), (2, 6, '2025-03-22 11:00:00'), (5, 6, '2025-03-23 12:00:00'),
(6, 6, '2025-03-24 13:00:00'), (7, 6, '2025-03-25 14:00:00'), (8, 6, '2025-03-26 15:00:00'),
(9, 6, '2025-03-27 16:00:00'), (10, 6, '2025-03-28 17:00:00'), (11, 6, '2025-03-29 18:00:00'),
(12, 6, '2025-03-30 19:00:00');

-- Thêm feedbacks với rating đa dạng
-- Course 4: High rating (4.9/5), nhiều feedbacks
INSERT INTO Feedbacks (UserID, CourseID, Content, Rating, CreatedAt) VALUES
(1, 4, 'Khóa học tuyệt vời! Giáo viên giảng rất dễ hiểu.', 5, '2025-01-17 10:00:00'),
(2, 4, 'Nội dung bài học logic, tiến độ hợp lý.', 5, '2025-01-18 11:00:00'),
(5, 4, 'Rất thích cách giảng của cô, sẽ giới thiệu cho bạn bè.', 5, '2025-01-19 12:00:00'),
(6, 4, 'Bài tập thực hành nhiều, giúp ôn tập tốt.', 4, '2025-01-20 13:00:00'),
(7, 4, 'Khóa học phù hợp với người mới bắt đầu.', 5, '2025-01-21 14:00:00'),
(8, 4, 'Giảng viên nhiệt tình trả lời câu hỏi.', 5, '2025-01-22 15:00:00'),
(9, 4, 'Video chất lượng cao, âm thanh rõ ràng.', 4, '2025-01-23 16:00:00'),
(10, 4, 'Nội dung cập nhật, sát với thực tế.', 5, '2025-01-24 17:00:00'),
(11, 4, 'Khóa học đáng đồng tiền.', 5, '2025-01-25 18:00:00'),
(12, 4, 'Rất hài lòng với khóa học này.', 5, '2025-01-26 19:00:00');

-- Course 7: High rating (4.7/5), nhiều feedbacks
INSERT INTO Feedbacks (UserID, CourseID, Content, Rating, CreatedAt) VALUES
(1, 7, 'Khóa hội thoại rất thực tế.', 5, '2025-03-03 10:00:00'),
(2, 7, 'Các tình huống cuộc sống rất hữu ích.', 5, '2025-03-04 11:00:00'),
(5, 7, 'Khóa học giúp mình tự tin hơn khi nói tiếng Nhật.', 4, '2025-03-05 12:00:00'),
(6, 7, 'Cách giảng hội thoại rất tự nhiên.', 5, '2025-03-06 13:00:00'),
(7, 7, 'Khóa học tuyệt vời cho việc du lịch Nhật Bản.', 5, '2025-03-07 14:00:00'),
(8, 7, 'Giảng viên bản ngữ, phát âm chuẩn.', 4, '2025-03-08 15:00:00'),
(9, 7, 'Bài tập nhóm rất thú vị.', 5, '2025-03-09 16:00:00'),
(10, 7, 'Khóa học đáng để đầu tư.', 5, '2025-03-10 17:00:00');

-- Course 6: High rating (4.8/5), nhiều feedbacks
INSERT INTO Feedbacks (UserID, CourseID, Content, Rating, CreatedAt) VALUES
(1, 6, 'Kanji N3 được dạy rất kỹ lưỡng.', 5, '2025-03-22 10:00:00'),
(2, 6, 'Cách viết kanji rất chuẩn.', 5, '2025-03-23 11:00:00'),
(5, 6, 'Khóa học kanji xuất sắc.', 4, '2025-03-24 12:00:00'),
(6, 6, 'Giảng viên rất chuyên nghiệp.', 5, '2025-03-25 13:00:00'),
(7, 6, 'Khóa học đáng tin cậy.', 5, '2025-03-26 14:00:00');

SELECT 'Sample data inserted successfully!' as Status;
