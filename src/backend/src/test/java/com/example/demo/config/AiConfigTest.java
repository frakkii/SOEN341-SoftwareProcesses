package com.example.demo.config;

import com.example.demo.service.DemoJobMatcher;
import com.example.demo.service.DemoResumeAdvisor;
import com.example.demo.service.OllamaChatClient;
import com.example.demo.service.OllamaJobMatcher;
import com.example.demo.service.OllamaResumeAdvisor;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

// Provider selection is local and does not make an Ollama request until a feature is used.
class AiConfigTest {

    private final AiConfig config = new AiConfig();
    private final OllamaChatClient ollama = new OllamaChatClient(
            RestClient.builder().baseUrl("http://localhost:11434").build(), new ObjectMapper());

    @Test
    void ollamaIsTheDefaultAndIsUsedForBothFeatures() {
        assertThat(config.resumeAdvisor("ollama", "", "qwen3.5:9b", ollama))
                .isInstanceOf(OllamaResumeAdvisor.class).extracting("demo").isNull();
        assertThat(config.jobMatcher("ollama", "", "qwen3.5:9b", ollama))
                .isInstanceOf(OllamaJobMatcher.class);
        assertThat(config.jobMatcher("ollama", "", "qwen3.5:9b", ollama).isDemo()).isFalse();
    }

    @Test
    void demoModeRemainsAvailableWithoutNetwork() {
        assertThat(config.resumeAdvisor("demo", "", "qwen3.5:9b", ollama)).isInstanceOf(DemoResumeAdvisor.class);
        assertThat(config.jobMatcher("demo", "", "qwen3.5:9b", ollama)).isInstanceOf(DemoJobMatcher.class);
    }
}
