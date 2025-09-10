package com.example.backend.dto.response;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class FileUploadResponse {
    private Long id;
    private String originalFilename;
    private String storedFilename;
    private Long fileSize;
    private String fileType;
    private String mimeType;
    private LocalDateTime uploadDate;
    private Boolean isProcessed;
    private Boolean isPublic;
    private Boolean allowReuse;
    private String processingStatus;
    private String message;
    private Object generatedQuiz; // ✅ đổi từ String sang Object

    // Constructor rút gọn (tương thích code cũ)
    public FileUploadResponse(Long id, String originalFilename, String storedFilename,
                              Long fileSize, String fileType, String mimeType,
                              LocalDateTime uploadDate, Boolean isProcessed,
                              Boolean isPublic, Boolean allowReuse,
                              String processingStatus, String message) {
        this.id = id;
        this.originalFilename = originalFilename;
        this.storedFilename = storedFilename;
        this.fileSize = fileSize;
        this.fileType = fileType;
        this.mimeType = mimeType;
        this.uploadDate = uploadDate;
        this.isProcessed = isProcessed;
        this.isPublic = isPublic;
        this.allowReuse = allowReuse;
        this.processingStatus = processingStatus;
        this.message = message;
    }

    public static FileUploadResponse fromEntity(com.example.backend.entity.UploadedFile file, String processingStatus) {
        return new FileUploadResponse(
                file.getId(),
                file.getOriginalFilename(),
                file.getStoredFilename(),
                file.getFileSize(),
                file.getFileType(),
                file.getMimeType(),
                file.getUploadDate(),
                file.getIsProcessed(),
                file.getIsPublic(),
                file.getAllowReuse(),
                processingStatus,
                "File uploaded successfully and processing started"
        );
    }

    public Object getGeneratedQuiz() {
        return generatedQuiz;
    }

    public void setGeneratedQuiz(Object generatedQuiz) {
        this.generatedQuiz = generatedQuiz;
    }
}
