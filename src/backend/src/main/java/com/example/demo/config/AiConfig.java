package com.example.demo.config;

import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.example.demo.service.ClaudeJobMatcher;
import com.example.demo.service.ClaudeResumeAdvisor;
import com.example.demo.service.DemoJobMatcher;
import com.example.demo.service.DemoResumeAdvisor;
import com.example.demo.service.JobMatcher;
import com.example.demo.service.ResumeAdvisor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Chooses how the AI features (resume suggestions and job matching) work. With an API key
// (ANTHROPIC_API_KEY, see application.properties) they call Claude; without one they use demo
// mode, so the app, the tests and CI all work with no key and no cost.
@Configuration
public class AiConfig {

    private static final Logger log = LoggerFactory.getLogger(AiConfig.class);

    @Bean
    public ResumeAdvisor resumeAdvisor(@Value("${careerconnect.ai.api-key:}") String apiKey,
                                       @Value("${careerconnect.ai.model:claude-opus-5-5}") String model) {
        if (apiKey == null || apiKey.isBlank()) {
            log.info("No ANTHROPIC_API_KEY set: AI resume suggestions run in demo mode (sample suggestions)");
            return new DemoResumeAdvisor();
        }
        log.info("AI resume suggestions use the Claude API with model {}", model);
        return new ClaudeResumeAdvisor(AnthropicOkHttpClient.builder().apiKey(apiKey).build(), model);
    }

    @Bean
    public JobMatcher jobMatcher(@Value("${careerconnect.ai.api-key:}") String apiKey,
                                 @Value("${careerconnect.ai.model:claude-opus-5-5}") String model) {
        if (apiKey == null || apiKey.isBlank()) {
            log.info("No ANTHROPIC_API_KEY set: AI job matching runs in demo mode (keyword overlap)");
            return new DemoJobMatcher();
        }
        log.info("AI job matching uses the Claude API with model {}", model);
        return new ClaudeJobMatcher(AnthropicOkHttpClient.builder().apiKey(apiKey).build(), model);
    }
}
