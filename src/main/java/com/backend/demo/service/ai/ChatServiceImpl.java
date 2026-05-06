package com.backend.demo.service.ai;

import com.backend.demo.dto.ChatRequest;
import com.backend.demo.dto.ChatResponse;
import com.backend.demo.dto.ProductDto;
import com.backend.demo.model.Product;
import com.backend.demo.repository.ProductRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChatServiceImpl implements ChatService {

    private final ProductRepository productRepository;
    private final ObjectMapper objectMapper;

    @Value("${openai.api.key:}")
    private String openAiApiKey;

    @Value("${openai.api.url:https://api.openai.com/v1/chat/completions}")
    private String openAiApiUrl;

    @Value("${gemini.api.key:}")
    private String geminiApiKey;

    @Value("${gemini.api.url:https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent}")
    private String geminiApiUrl;

    @Value("${openai.model:gpt-3.5-turbo}")
    private String openAiModel;

    @Override
    public ChatResponse askQuestion(ChatRequest request) {
        List<Product> products = productRepository.findByNameContainingIgnoreCase(extractSearchTerm(request.getQuestion()));
        String prompt = buildPrompt(request.getQuestion(), products);

        ChatResponse response = new ChatResponse();
        response.setPrompt(prompt);
        response.setMatchedProducts(products.stream().map(this::mapToProductDto).collect(Collectors.toList()));

        if (openAiApiKey == null || openAiApiKey.isBlank()) {
            if (geminiApiKey == null || geminiApiKey.isBlank()) {
                response.setAnswer("AI keys not configured. Please set OPENAI_API_KEY or GEMINI_API_KEY in environment variables.");
                return response;
            } else {
                try {
                    String answer = callGemini(prompt);
                    response.setAnswer(answer);
                } catch (Exception e) {
                    log.error("Error calling Gemini API", e);
                    response.setAnswer("AI service unavailable: " + e.getMessage());
                }
            }
        } else {
            try {
                String answer = callOpenAi(prompt);
                response.setAnswer(answer);
            } catch (Exception e) {
                log.warn("OpenAI failed, trying Gemini", e);
                if (geminiApiKey != null && !geminiApiKey.isBlank()) {
                    try {
                        String answer = callGemini(prompt);
                        response.setAnswer(answer);
                    } catch (Exception geminiError) {
                        log.error("Both AI services failed", geminiError);
                        response.setAnswer("AI services unavailable: OpenAI and Gemini both failed.");
                    }
                } else {
                    response.setAnswer("AI service unavailable: " + e.getMessage());
                }
            }
        }

        return response;
    }

    private String callOpenAi(String prompt) throws IOException, InterruptedException {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(20))
                .build();

        Map<String, Object> requestBody = Map.of(
                "model", openAiModel,
                "messages", List.of(
                        Map.of("role", "system", "content", "Kamu adalah asisten cerdas untuk toko online. Jawab singkat, jelas, dan selalu gunakan data produk yang sudah tersedia."),
                        Map.of("role", "user", "content", prompt)
                ),
                "temperature", 0.2,
                "max_tokens", 250
        );

        String jsonBody = objectMapper.writeValueAsString(requestBody);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(openAiApiUrl))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + openAiApiKey)
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();

        HttpResponse<String> httpResponse = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (httpResponse.statusCode() != 200) {
            throw new IOException("OpenAI returned status " + httpResponse.statusCode() + ": " + httpResponse.body());
        }

        JsonNode root = objectMapper.readTree(httpResponse.body());
        return root.path("choices").get(0).path("message").path("content").asText("Maaf, tidak ada jawaban dari AI.");
    }

    private String callGemini(String prompt) throws IOException, InterruptedException {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(20))
                .build();

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(
                                Map.of("text", "Kamu adalah asisten cerdas untuk toko online. Jawab singkat, jelas, dan selalu gunakan data produk yang sudah tersedia.\n\n" + prompt)
                        ))
                ),
                "generationConfig", Map.of(
                        "temperature", 0.2,
                        "maxOutputTokens", 250
                )
        );

        String jsonBody = objectMapper.writeValueAsString(requestBody);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(geminiApiUrl + "?key=" + geminiApiKey))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();

        HttpResponse<String> httpResponse = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (httpResponse.statusCode() != 200) {
            throw new IOException("Gemini returned status " + httpResponse.statusCode() + ": " + httpResponse.body());
        }

        JsonNode root = objectMapper.readTree(httpResponse.body());
        return root.path("candidates").get(0).path("content").path("parts").get(0).path("text").asText("Maaf, tidak ada jawaban dari AI.");
    }

    private String buildPrompt(String question, List<Product> products) {
        StringBuilder builder = new StringBuilder();
        builder.append("Data produk yang tersedia:\n");

        if (products.isEmpty()) {
            builder.append("Tidak ditemukan produk yang cocok dengan pertanyaan. \nGunakan informasi produk umum yang ada di database.\n");
        } else {
            products.forEach(product -> builder.append(String.format("- %s: stok %d, harga %.2f\n", product.getName(), product.getStock(), product.getPrice())));
        }

        builder.append("\nPertanyaan pengguna: ").append(question).append("\n");
        builder.append("Jawab pertanyaan ini hanya dengan fakta yang tersedia di data produk di atas. Jangan jawab umum.");
        return builder.toString();
    }

    private String extractSearchTerm(String question) {
        String lower = question.toLowerCase();
        if (lower.contains("produk")) {
            int index = lower.indexOf("produk");
            String substring = lower.substring(index + 7).trim();
            if (!substring.isBlank()) {
                return substring.replaceAll("[^a-z0-9 ]", "");
            }
        }
        return question;
    }

    private ProductDto mapToProductDto(Product product) {
        ProductDto dto = new ProductDto();
        dto.setId(product.getId());
        dto.setName(product.getName());
        dto.setStock(product.getStock());
        dto.setPrice(product.getPrice());
        return dto;
    }
}
