package com.example.demo.service;

import com.example.demo.service.NotificationService.NotificationResponse;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class NotificationPushServiceTest {

    private static final NotificationResponse NOTIFICATION = new NotificationResponse(
            1L, "Junior Developer", "A new posting matches your field.", "NEW_JOB_POSTING",
            "job.html?id=1", Instant.now(), false, null);

    private final NotificationPushService pushService = new NotificationPushService();

    @Test
    void deliversToALiveSubscriber() throws IOException {
        SseEmitter emitter = mock(SseEmitter.class);
        pushService.subscribe("Job Seeker", 7, emitter);

        pushService.publish("Job Seeker", 7, NOTIFICATION);

        verify(emitter).send(any(SseEmitter.SseEventBuilder.class));
    }

    // Regression: a closed browser tab made completeWithError throw IllegalStateException,
    // which escaped publish() and turned a successful posting/application into a 500.
    @Test
    void closedStreamDoesNotFailTheCaller() throws IOException {
        SseEmitter emitter = mock(SseEmitter.class);
        doThrow(new IOException("connection aborted")).when(emitter).send(any(SseEmitter.SseEventBuilder.class));
        doThrow(new IllegalStateException("AsyncContext already errored")).when(emitter).completeWithError(any());
        pushService.subscribe("Job Seeker", 7, emitter);

        assertDoesNotThrow(() -> pushService.publish("Job Seeker", 7, NOTIFICATION));
        // The dead subscriber was dropped, so a second publish doesn't try it again
        assertDoesNotThrow(() -> pushService.publish("Job Seeker", 7, NOTIFICATION));
        verify(emitter, times(1)).send(any(SseEmitter.SseEventBuilder.class));
    }

    @Test
    void sendRejectedByAFailedAsyncRequestDoesNotFailTheCaller() throws IOException {
        SseEmitter emitter = mock(SseEmitter.class);
        doThrow(new IllegalStateException("ResponseBodyEmitter has already completed with error"))
                .when(emitter).send(any(SseEmitter.SseEventBuilder.class));
        pushService.subscribe("Recruiter", 3, emitter);

        assertDoesNotThrow(() -> pushService.publish("Recruiter", 3, NOTIFICATION));
    }

    @Test
    void publishingToSomeoneWithNoOpenTabIsANoOp() {
        assertDoesNotThrow(() -> pushService.publish("Recruiter", 99, NOTIFICATION));
    }
}
