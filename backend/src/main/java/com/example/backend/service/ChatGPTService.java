package com.example.backend.service;

import com.example.backend.dto.request.ChatRequest;
import com.example.backend.dto.response.ChatResponse;
import com.example.backend.entity.ChatMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;

@Service
@Slf4j
public class ChatGPTService {

    @Value("${openai.api.key}")
    private String apiKey;

    @Value("${openai.api.url}")
    private String apiUrl;

    private final RestTemplate restTemplate;

    public ChatGPTService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * Hàm chính gọi AI để sinh câu hỏi quiz từ nội dung text
     */
    public ChatResponse generateQuestions(String content, int numberOfQuestions, String difficulty) {
        try {
            log.debug("Calling AI with content length: {}, questions: {}, difficulty: {}",
                    content.length(), numberOfQuestions, difficulty);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            String prompt = buildPrompt(content, numberOfQuestions, difficulty);

            ChatRequest request = ChatRequest.builder()
                    .model("gpt-4o-mini")
                    .messages(Arrays.asList(
                            new ChatMessage("system", "Bạn là một chuyên gia tạo câu hỏi trắc nghiệm và tự luận. Trả lời theo định dạng JSON chính xác."),
                            new ChatMessage("user", prompt)
                    ))
                    .build();

            HttpEntity<ChatRequest> entity = new HttpEntity<>(request, headers);
            ResponseEntity<ChatResponse> response = restTemplate.exchange(
                    apiUrl, HttpMethod.POST, entity, ChatResponse.class);

            return response.getBody();

        } catch (Exception e) {
            log.error("Lỗi khi gọi Chat API: ", e);
            throw new RuntimeException("Không thể tạo câu hỏi từ AI: " + e.getMessage());
        }
    }

    /**
     * Hàm dùng cho luồng upload file:
     * - Nhận nội dung đã trích xuất từ file (text)
     * - Gọi AI tóm tắt nội dung
     * - Gọi lại AI để sinh quiz dựa trên bản tóm tắt
     */
    public ChatResponse generateQuizFromFileContent(String fileContent, int numberOfQuestions, String difficulty) {
        try {
            log.info("🧩 Bắt đầu xử lý nội dung từ file upload...");
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            // Bước 1: Gọi AI tóm tắt nội dung file
            String summarizePrompt = String.format("""
                    Hãy tóm tắt ngắn gọn nội dung sau bằng tiếng Việt, giữ nguyên các thuật ngữ, tên riêng, hoặc từ khóa tiếng Anh (ví dụ: API, Java, Microsoft...).
                    Tránh diễn giải lan man, chỉ nêu các ý chính, trọng tâm, độ dài khoảng 200-300 từ.
                    === Nội dung cần tóm tắt ===
                    %s
                    """, fileContent);

            ChatRequest summarizeRequest = ChatRequest.builder()
                    .model("gpt-4o-mini")
                    .messages(Arrays.asList(
                            new ChatMessage("system", "Bạn là chuyên gia tóm tắt nội dung."),
                            new ChatMessage("user", summarizePrompt)
                    ))
                    .build();

            HttpEntity<ChatRequest> summarizeEntity = new HttpEntity<>(summarizeRequest, headers);
            ResponseEntity<ChatResponse> summarizeResponse = restTemplate.exchange(
                    apiUrl, HttpMethod.POST, summarizeEntity, ChatResponse.class);

            String summarizedContent = summarizeResponse.getBody() != null &&
                    summarizeResponse.getBody().getChoices() != null &&
                    !summarizeResponse.getBody().getChoices().isEmpty()
                    ? summarizeResponse.getBody().getChoices().get(0).getMessage().getContent()
                    : fileContent;

            log.info("✅ Đã tóm tắt nội dung file, độ dài sau tóm tắt: {}", summarizedContent.length());

            // Bước 2: Sinh quiz dựa vào bản tóm tắt
            return generateQuestions(summarizedContent, numberOfQuestions, difficulty);

        } catch (Exception e) {
            log.error("❌ Lỗi khi tạo quiz từ file: ", e);
            throw new RuntimeException("Không thể tạo quiz từ nội dung file: " + e.getMessage());
        }
    }

    /**
     * Prompt sinh quiz (được tái sử dụng)
     */
    private String buildPrompt(String content, int numberOfQuestions, String difficulty) {
        return String.format(
                """
                Dựa vào nội dung sau, hãy tạo ra một bài kiểm tra (quiz) hoàn chỉnh bao gồm %d câu hỏi với độ khó %s.

                === Yêu cầu đặc biệt về ngôn ngữ ===
                - Toàn bộ câu hỏi, đáp án, mô tả và giải thích phải được viết **bằng tiếng Việt**.
                - Tuy nhiên, **giữ nguyên các tên riêng, ký hiệu, từ khóa hoặc thuật ngữ tiếng Anh** (ví dụ: Microsoft, Java, ChatGPT, API, Machine Learning, HTTP, v.v...).
                - Nếu trong nội dung có đoạn hoặc tiêu đề bằng tiếng Anh, hãy giữ nguyên phần đó và chỉ dịch phần còn lại để đảm bảo tính chính xác học thuật.

                === Yêu cầu về cấu trúc tổng thể ===
                - `title`: Tiêu đề của bài kiểm tra (ngắn gọn, hấp dẫn).
                - `description`: Mô tả chi tiết hơn về nội dung và mục tiêu của bài kiểm tra.
                - `summary`: Tóm tắt ngắn gọn nội dung chi tiết chính.
                - `questions`: Mảng chứa các câu hỏi.

                === Các loại câu hỏi hợp lệ (questionType) ===
                1. MULTIPLE_CHOICE:
                   - Chọn duy nhất 1 đáp án đúng từ 4 đáp án.
                   - Trả về 4 đáp án, chỉ 1 đáp án có `"isCorrect": true`.
        
                2. MULTIPLE_SELECT:
                   - Chọn nhiều đáp án đúng từ 4 đáp án.
                   - Phải có ít nhất 2 đáp án đúng (`isCorrect: true`).
        
                3. TRUE_FALSE:
                   - Câu hỏi chỉ có 2 đáp án: "Đúng" và "Sai".
                   - Một trong 2 sẽ là `"isCorrect": true`.

                === Nội dung dùng để tạo câu hỏi ===
                %s
        
                === Yêu cầu chung cho mỗi câu hỏi ===
                - `questionText`: nội dung câu hỏi
                - `questionType`: đúng như mô tả ở trên
                - `explanation`: giải thích tại sao đúng
                - `points`: mặc định là 1000
                - `orderIndex`: số thứ tự câu hỏi (1 đến %d)
                - `timeLimit`: thời gian giới hạn (10-15 giây)
                - `answers`: chỉ dùng cho MULTIPLE_CHOICE, MULTIPLE_SELECT, TRUE_FALSE
        
                === Cấu trúc JSON mong muốn ===
                {
                  "title": "Ví dụ: Bài kiểm tra về Lịch sử Việt Nam",
                  "description": "Đây là bài kiểm tra nhằm đánh giá kiến thức của bạn về các triều đại phong kiến Việt Nam.",
                  "summary": "Bài kiểm tra bao gồm các câu hỏi về nhà Lý, Trần, Lê.",
                  "questions": [
                    {
                      "questionText": "Ví dụ: Trái đất quay quanh Mặt trời là đúng hay sai?",
                      "questionType": "TRUE_FALSE",
                      "explanation": "Trái đất quay quanh Mặt trời là kiến thức thiên văn cơ bản.",
                      "points": 1000,
                      "orderIndex": 1,
                      "timeLimit": 15,
                      "answers": [
                        {
                          "answerText": "Đúng",
                          "isCorrect": true,
                          "orderIndex": 1
                        },
                        {
                          "answerText": "Sai",
                          "isCorrect": false,
                          "orderIndex": 2
                        }
                      ]
                    }
                  ]
                }
        
                === Lưu ý quan trọng ===
                - Trả về đúng định dạng JSON, không bọc trong Markdown (` ``` `).
                - Không thêm lời giải thích ngoài JSON.
                - Tránh trùng lặp nội dung câu hỏi hoặc đáp án.
                - Sử dụng tiếng Việt, từ ngữ rõ ràng, chuẩn xác.
                - Đảm bảo JSON hoàn chỉnh với tất cả các dấu ngoặc `{}` và `[]` được đóng đúng.
                """,
                numberOfQuestions, difficulty, content, numberOfQuestions
        );
    }
}
