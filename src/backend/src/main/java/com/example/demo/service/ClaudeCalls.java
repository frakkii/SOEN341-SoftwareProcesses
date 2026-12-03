package com.example.demo.service;

import com.anthropic.client.AnthropicClient;
import com.anthropic.core.JsonValue;
import com.anthropic.errors.AnthropicInvalidDataException;
import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.AnthropicServiceException;
import com.anthropic.errors.RateLimitException;
import com.anthropic.errors.UnauthorizedException;
import com.anthropic.models.messages.Base64PdfSource;
import com.anthropic.models.messages.ContentBlockParam;
import com.anthropic.models.messages.DocumentBlockParam;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.StructuredMessage;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import com.anthropic.models.messages.StructuredTextBlock;
import com.anthropic.models.messages.TextBlockParam;
import com.example.demo.exception.ApplicationException;
import com.example.demo.service.ResumeAdvisor.ResumeContent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;

import java.util.Base64;
import java.util.List;

// What the AI features share when they call the Claude API: how a resume is sent, how a request
// with structured output is built, and how every kind of failure becomes a clear message for the
// job seeker (503 when it's worth trying again, 422 when the AI refused this input).
final class ClaudeCalls {

    private static final Logger log = LoggerFactory.getLogger(ClaudeCalls.class);

    // The wording a feature uses in its error messages, e.g. "AI resume help" and "review your resume"
    record Wording(String feature, String action, String refusal) {
    }

    private ClaudeCalls() {
    }

    // PDFs go as PDF documents (Claude reads the layout too); DOCX resumes as their extracted text.
    // escapeTags: see dataText. The resume optimizer leaves it off because it must quote every
    // line back exactly as written.
    static ContentBlockParam resumeBlock(ResumeContent resume, boolean escapeTags) {
        if (resume.isPdf()) {
            return ContentBlockParam.ofDocument(DocumentBlockParam.builder()
                    .source(Base64PdfSource.builder()
                            .data(Base64.getEncoder().encodeToString(resume.pdf()))
                            .build())
                    .title(resume.fileName())
                    .build());
        }
        if (!escapeTags) {
            return text("<resume file=\"" + resume.fileName() + "\">\n" + resume.text() + "\n</resume>");
        }
        return text("<resume file=\"" + dataText(resume.fileName()).replace('"', '\'') + "\">\n"
                + dataText(resume.text()) + "\n</resume>");
    }

    static ContentBlockParam text(String text) {
        return ContentBlockParam.ofText(TextBlockParam.builder().text(text).build());
    }

    // Text from a resume or posting goes inside our own <tags>, so it must not be able to close
    // them early: angle brackets are swapped for look-alike characters that end no tag
    static String dataText(String value) {
        return value == null ? "" : value.replace('<', '‹').replace('>', '›');
    }

    static <T> T ask(AnthropicClient client, String model, String systemPrompt, List<ContentBlockParam> blocks,
                     Class<T> outputType, long maxTokens, Wording wording) {
        StructuredMessageCreateParams<T> params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(maxTokens)
                .system(systemPrompt)
                .outputConfig(outputType)
                .addUserMessageOfContentBlockParams(blocks)
                // If Claude declines a request, retry it on a fallback model chosen by the API
                .putAdditionalHeader("anthropic-beta", "server-side-fallback-2026-07-01")
                .putAdditionalBodyProperty("fallbacks", JsonValue.from("default"))
                .build();

        StructuredMessage<T> response;
        try {
            response = client.messages().create(params);
        } catch (UnauthorizedException e) {
            log.error("Claude API rejected the API key", e);
            throw unavailable(wording.feature() + " isn't set up correctly right now. Please tell the CareerConnect team.", e);
        } catch (RateLimitException e) {
            log.warn("Claude API rate limit reached", e);
            throw unavailable(wording.feature() + " is busy right now. Please try again in a minute.", e);
        } catch (AnthropicServiceException e) {
            log.error("Claude API returned an error ({})", e.statusCode(), e);
            throw unavailable("The AI couldn't " + wording.action() + " right now. Please try again later.", e);
        } catch (AnthropicIoException e) {
            log.error("Could not reach the Claude API", e);
            throw unavailable("The AI couldn't be reached right now. Please try again later.", e);
        }

        if (response.stopReason().filter(StopReason.REFUSAL::equals).isPresent()) {
            throw new ApplicationException(HttpStatus.valueOf(422), wording.refusal());
        }
        if (response.stopReason().filter(StopReason.MAX_TOKENS::equals).isPresent()) {
            throw unavailable("The AI's answer was cut off. Please try again.");
        }
        try {
            return response.content().stream()
                    .flatMap(block -> block.text().stream())
                    .map(StructuredTextBlock::text)
                    .findFirst()
                    .orElseThrow(() -> unavailable("The AI didn't return an answer. Please try again."));
        } catch (AnthropicInvalidDataException e) {
            log.error("Claude API reply did not match the expected format", e);
            throw unavailable("The AI's answer came back in an unexpected format. Please try again.", e);
        }
    }

    static ApplicationException unavailable(String message) {
        return new ApplicationException(HttpStatus.SERVICE_UNAVAILABLE, message);
    }

    static ApplicationException unavailable(String message, Throwable cause) {
        return new ApplicationException(HttpStatus.SERVICE_UNAVAILABLE, message, cause);
    }
}
