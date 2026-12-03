package com.example.demo.config;

import com.example.demo.service.ClaudeJobMatcher;
import com.example.demo.service.ClaudeResumeAdvisor;
import com.example.demo.service.DemoJobMatcher;
import com.example.demo.service.DemoResumeAdvisor;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// Building the advisor never calls the API, so this needs no network or real key
class AiConfigTest {

    private final AiConfig config = new AiConfig();

    @Test
    void noApiKeyMeansDemoMode() {
        assertThat(config.resumeAdvisor("", "claude-opus-5-5")).isInstanceOf(DemoResumeAdvisor.class);
        assertThat(config.resumeAdvisor("   ", "claude-opus-5-5").isDemo()).isTrue();
        assertThat(config.resumeAdvisor(null, "claude-opus-5-5").isDemo()).isTrue();
    }

    @Test
    void anApiKeyMeansClaude() {
        var advisor = config.resumeAdvisor("sk-ant-test-not-a-real-key", "claude-opus-5-5");
        assertThat(advisor).isInstanceOf(ClaudeResumeAdvisor.class);
        assertThat(advisor.isDemo()).isFalse();
    }

    @Test
    void jobMatchingUsesTheSameKey() {
        assertThat(config.jobMatcher("", "claude-opus-5-5")).isInstanceOf(DemoJobMatcher.class);
        assertThat(config.jobMatcher(null, "claude-opus-5-5").isDemo()).isTrue();
        var matcher = config.jobMatcher("sk-ant-test-not-a-real-key", "claude-opus-5-5");
        assertThat(matcher).isInstanceOf(ClaudeJobMatcher.class);
        assertThat(matcher.isDemo()).isFalse();
    }
}
