package com.example.demo.config;

import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.example.demo.service.ClaudeJobMatcher;
import com.example.demo.service.ClaudeResumeAdvisor;
import com.example.demo.service.DemoJobMatcher;
import com.example.demo.service.DemoResumeAdvisor;
import com.example.demo.service.JobMatcher;
import com.example.demo.service.OllamaChatClient;
import com.example.demo.service.OllamaJobMatcher;
import com.example.demo.service.OllamaResumeAdvisor;
import com.example.demo.service.ResumeAdvisor;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

// Selects one AI provider for resume suggestions and job matching. Ollama is the local default;
// demo mode remains available for tests/CI, and Anthropic can still be selected explicitly.
@Configuration
public class AiConfig {

    private static final Logger log = LoggerFactory.getLogger(AiConfig.class);

    @Bean
    public OllamaChatClient ollamaChatClient(@Value("${careerconnect.ai.ollama.base-url:http://localhost:11434}") String baseUrl,
                                             ObjectMapper objectMapper) {
        return new OllamaChatClient(RestClient.builder().baseUrl(baseUrl).build(), objectMapper);
    }

    @Bean
    public ResumeAdvisor resumeAdvisor(@Value("${careerconnect.ai.provider:ollama}") String provider,
                                       @Value("${careerconnect.ai.api-key:}") String apiKey,
                                       @Value("${careerconnect.ai.model:qwen3.5:9b}") String model,
                                       OllamaChatClient ollama) {
        return switch (provider.toLowerCase(java.util.Locale.ROOT)) {
            case "ollama" -> {
                log.info("AI resume suggestions use local Ollama model {}", model);
                yield new OllamaResumeAdvisor(ollama, model);
            }
            case "anthropic" -> {
                requireApiKey(apiKey);
                log.info("AI resume suggestions use Anthropic model {}", model);
                yield new ClaudeResumeAdvisor(AnthropicOkHttpClient.builder().apiKey(apiKey).build(), model);
            }
            case "demo" -> new DemoResumeAdvisor();
            default -> throw new IllegalStateException("Unknown careerconnect.ai.provider: " + provider);
        };
    }

    @Bean
    public JobMatcher jobMatcher(@Value("${careerconnect.ai.provider:ollama}") String provider,
                                 @Value("${careerconnect.ai.api-key:}") String apiKey,
                                 @Value("${careerconnect.ai.model:qwen3.5:9b}") String model,
                                 OllamaChatClient ollama) {
        return switch (provider.toLowerCase(java.util.Locale.ROOT)) {
            case "ollama" -> {
                log.info("AI job matching uses local Ollama model {}", model);
                yield new OllamaJobMatcher(ollama, model);
            }
            case "anthropic" -> {
                requireApiKey(apiKey);
                log.info("AI job matching uses Anthropic model {}", model);
                yield new ClaudeJobMatcher(AnthropicOkHttpClient.builder().apiKey(apiKey).build(), model);
            }
            case "demo" -> new DemoJobMatcher();
            default -> throw new IllegalStateException("Unknown careerconnect.ai.provider: " + provider);
        };
    }

    private static void requireApiKey(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("CAREERCONNECT_AI_PROVIDER=anthropic requires ANTHROPIC_API_KEY");
        }
    }
}
