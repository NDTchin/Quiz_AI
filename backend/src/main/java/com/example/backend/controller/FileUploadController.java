package com.example.backend.controller;

import com.example.backend.dto.response.ApiResponse;
import com.example.backend.dto.response.FileInfoResponse;
import com.example.backend.dto.response.FileUploadResponse;
import com.example.backend.entity.Quiz;
import com.example.backend.entity.UploadedFile;
import com.example.backend.entity.User;
import com.example.backend.service.ChatGPTService;
import com.example.backend.service.FileProcessingService;
import com.example.backend.service.FileUploadService;
import com.example.backend.service.QuizService;
import com.example.backend.dto.response.ChatResponse;
import com.example.backend.dto.generated.GeneratedQuizResponse;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.constraints.NotNull;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
@Slf4j
public class FileUploadController {

    private final FileUploadService fileUploadService;
    private final FileProcessingService fileProcessingService;
    private final ChatGPTService chatGPTService;
    private final QuizService quizService;
    private final ObjectMapper objectMapper;

    /**
     * POST /api/files/upload - Upload file → GPT tạo quiz → Lưu file & quiz → Trả kết quả
     */
    @PostMapping("/upload")
    public ResponseEntity<ApiResponse<FileUploadWithQuizResponse>> uploadFile(
            @RequestParam("file") @NotNull MultipartFile file,
            @RequestParam(value = "isPublic", defaultValue = "false") Boolean isPublic,
            @RequestParam(value = "allowReuse", defaultValue = "true") Boolean allowReuse,
            @RequestParam(value = "numberOfQuestions", defaultValue = "10") Integer numberOfQuestions,
            @RequestParam(value = "difficulty", defaultValue = "medium") String difficulty,
            @RequestParam(value = "quizTitle", required = false) String quizTitle,
            @RequestParam(value = "quizDescription", required = false) String quizDescription,
            @AuthenticationPrincipal User user) {

        try {
            log.info("📤 Bắt đầu upload file: {} bởi user: {}", 
                    file.getOriginalFilename(), user != null ? user.getId() : "anonymous");

            // BƯỚC 1: Đọc nội dung file
            String fileContent = extractFileContent(file);
            if (fileContent == null || fileContent.isBlank()) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("Không thể đọc nội dung file hoặc file rỗng"));
            }
            log.info("✅ Đọc được {} ký tự từ file", fileContent.length());

            // BƯỚC 2: Gọi GPT tạo quiz (trước khi lưu file)
            GeneratedQuizResponse generatedQuiz = null;
            try {
                log.info("🤖 Đang gọi GPT để tạo {} câu hỏi với độ khó: {}", numberOfQuestions, difficulty);
                ChatResponse chatResponse = chatGPTService.generateQuestions(
                        fileContent, numberOfQuestions, difficulty);
                
                if (chatResponse != null && chatResponse.getChoices() != null 
                        && !chatResponse.getChoices().isEmpty()) {
                    String aiResponse = chatResponse.getChoices().get(0).getMessage().getContent();
                    
                    // Làm sạch markdown wrapper nếu có
                    if (aiResponse.startsWith("```json")) {
                        aiResponse = aiResponse.replaceFirst("```json\\s*", "")
                                              .replaceFirst("```\\s*$", "");
                    }
                    
                    generatedQuiz = objectMapper.readValue(aiResponse, GeneratedQuizResponse.class);
                    log.info("✅ GPT đã tạo {} câu hỏi thành công", 
                            generatedQuiz.getQuestions() != null ? generatedQuiz.getQuestions().size() : 0);
                }
            } catch (Exception ex) {
                log.error("❌ Lỗi khi gọi GPT: {}", ex.getMessage(), ex);
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(ApiResponse.error("Lỗi khi tạo quiz từ GPT: " + ex.getMessage()));
            }

            if (generatedQuiz == null || generatedQuiz.getQuestions() == null 
                    || generatedQuiz.getQuestions().isEmpty()) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(ApiResponse.error("GPT không tạo được câu hỏi từ file này"));
            }

            // BƯỚC 3: Lưu file vào database
            UploadedFile uploadedFile = fileUploadService.uploadFile(file, user, isPublic, allowReuse);
            
            // Cập nhật processedContent (quan trọng cho việc tạo quiz sau này)
            uploadedFile.setProcessedContent(fileContent);
            uploadedFile.setIsProcessed(true);
            uploadedFile = fileUploadService.saveFile(uploadedFile); // Cần thêm method này trong FileUploadService
            
            log.info("✅ Đã lưu file với ID: {}", uploadedFile.getId());

            // BƯỚC 4: Tạo và lưu Quiz vào database
            Quiz savedQuiz = null;
            try {
                // Sử dụng title từ GPT hoặc từ request hoặc từ tên file
                String finalTitle = quizTitle != null && !quizTitle.isBlank() 
                        ? quizTitle 
                        : (generatedQuiz.getTitle() != null && !generatedQuiz.getTitle().isBlank()
                            ? generatedQuiz.getTitle()
                            : "Quiz từ " + file.getOriginalFilename());
                
                String finalDescription = quizDescription != null && !quizDescription.isBlank()
                        ? quizDescription
                        : "Quiz được tạo tự động từ file " + file.getOriginalFilename();

                savedQuiz = quizService.saveGeneratedQuizFromFile(
                        finalTitle,
                        finalDescription,
                        generatedQuiz,
                        user,
                        uploadedFile
                );
                
                log.info("✅ Đã lưu quiz với ID: {} gồm {} câu hỏi", 
                        savedQuiz.getId(), savedQuiz.getQuestions().size());
                
            } catch (Exception ex) {
                log.error("❌ Lỗi khi lưu quiz: {}", ex.getMessage(), ex);
                // File đã được lưu, nhưng quiz thất bại - vẫn trả về thông tin file
                FileUploadWithQuizResponse response = new FileUploadWithQuizResponse();
                response.setFile(FileInfoResponse.fromEntity(uploadedFile));
                response.setQuizCreated(false);
                response.setError("Lưu quiz thất bại: " + ex.getMessage());
                
                return ResponseEntity.status(HttpStatus.PARTIAL_CONTENT)
                        .body(ApiResponse.success(response, 
                                "File đã upload nhưng không tạo được quiz"));
            }

            // BƯỚC 5: Tạo response hoàn chỉnh
            FileUploadWithQuizResponse response = new FileUploadWithQuizResponse();
            response.setFile(FileInfoResponse.fromEntity(uploadedFile));
            response.setQuizCreated(true);
            response.setQuizId(savedQuiz.getId());
            response.setQuizTitle(savedQuiz.getTitle());
            response.setQuestionCount(savedQuiz.getQuestions().size());
            response.setGeneratedQuiz(generatedQuiz); // Trả cả nội dung quiz để preview

            return ResponseEntity.ok(ApiResponse.success(response, 
                    "Upload file và tạo quiz thành công!"));

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Request không hợp lệ: {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Yêu cầu không hợp lệ: " + e.getMessage()));

        } catch (Exception e) {
            log.error("❌ Lỗi không xác định khi upload file", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Lỗi hệ thống: " + e.getMessage()));
        }
    }

    /**
     * Đọc nội dung file (PDF hoặc text)
     */
    private String extractFileContent(MultipartFile file) {
        try {
            String fileName = file.getOriginalFilename();
            if (fileName != null && fileName.toLowerCase().endsWith(".pdf")) {
                // Đọc file PDF
                try (PDDocument document = PDDocument.load(file.getInputStream())) {
                    PDFTextStripper stripper = new PDFTextStripper();
                    String content = stripper.getText(document);
                    log.debug("📄 Đọc PDF: {} trang, {} ký tự", 
                            document.getNumberOfPages(), content.length());
                    return content;
                }
            } else {
                // Đọc file text
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(file.getInputStream()))) {
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line).append("\n");
                    }
                    log.debug("📝 Đọc text file: {} ký tự", sb.length());
                    return sb.toString();
                }
            }
        } catch (Exception e) {
            log.error("❌ Lỗi khi đọc file: {}", e.getMessage(), e);
            return null;
        }
    }

    // ==============================================
    // DTO cho response
    // ==============================================
    
    public static class FileUploadWithQuizResponse {
        private FileInfoResponse file;
        private boolean quizCreated;
        private Long quizId;
        private String quizTitle;
        private Integer questionCount;
        private GeneratedQuizResponse generatedQuiz;
        private String error;

        // Getters & Setters
        public FileInfoResponse getFile() { return file; }
        public void setFile(FileInfoResponse file) { this.file = file; }
        
        public boolean isQuizCreated() { return quizCreated; }
        public void setQuizCreated(boolean quizCreated) { this.quizCreated = quizCreated; }
        
        public Long getQuizId() { return quizId; }
        public void setQuizId(Long quizId) { this.quizId = quizId; }
        
        public String getQuizTitle() { return quizTitle; }
        public void setQuizTitle(String quizTitle) { this.quizTitle = quizTitle; }
        
        public Integer getQuestionCount() { return questionCount; }
        public void setQuestionCount(Integer questionCount) { this.questionCount = questionCount; }
        
        public GeneratedQuizResponse getGeneratedQuiz() { return generatedQuiz; }
        public void setGeneratedQuiz(GeneratedQuizResponse generatedQuiz) { 
            this.generatedQuiz = generatedQuiz; 
        }
        
        public String getError() { return error; }
        public void setError(String error) { this.error = error; }
    }

    // ==============================================
    // Các API cũ giữ nguyên
    // ==============================================

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<FileStatsResponse>> getUserFileStats(
            @AuthenticationPrincipal User user) {
        try {
            long fileCount = fileUploadService.getUserFileCount(user);
            Long totalSize = fileUploadService.getUserTotalFileSize(user);
            FileStatsResponse stats = new FileStatsResponse(fileCount, totalSize);
            return ResponseEntity.ok(ApiResponse.success(stats));
        } catch (Exception e) {
            log.error("Error getting file stats", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to get file stats"));
        }
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<FileInfoResponse>>> getUserFiles(
            @AuthenticationPrincipal User user) {
        try {
            List<UploadedFile> files = fileUploadService.getUserFiles(user);
            List<FileInfoResponse> response = files.stream()
                    .map(FileInfoResponse::fromEntity)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(ApiResponse.success(response));
        } catch (Exception e) {
            log.error("Error getting user files", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to get files"));
        }
    }

    @GetMapping("/{id:\\d+}")
    public ResponseEntity<ApiResponse<FileInfoResponse>> getFileById(
            @PathVariable Long id, @AuthenticationPrincipal User user) {
        try {
            Optional<UploadedFile> fileOpt = fileUploadService.getFileById(id, user);
            if (fileOpt.isEmpty()) return ResponseEntity.notFound().build();
            FileInfoResponse response = FileInfoResponse.fromEntity(fileOpt.get());
            return ResponseEntity.ok(ApiResponse.success(response));
        } catch (Exception e) {
            log.error("Error getting file by id: {}", id, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to get file"));
        }
    }

    @DeleteMapping("/{id:\\d+}")
    public ResponseEntity<ApiResponse<Void>> deleteFile(
            @PathVariable Long id, @AuthenticationPrincipal User user) {
        try {
            fileUploadService.deleteFile(id, user);
            return ResponseEntity.ok(ApiResponse.success(null, "File deleted successfully"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ApiResponse.error("Access denied"));
        } catch (Exception e) {
            log.error("Error deleting file: {}", id, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to delete file"));
        }
    }

    public static class FileStatsResponse {
        private long totalFiles;
        private Long totalSize;

        public FileStatsResponse(long totalFiles, Long totalSize) {
            this.totalFiles = totalFiles;
            this.totalSize = totalSize;
        }

        public long getTotalFiles() { return totalFiles; }
        public Long getTotalSize() { return totalSize; }
    }
}