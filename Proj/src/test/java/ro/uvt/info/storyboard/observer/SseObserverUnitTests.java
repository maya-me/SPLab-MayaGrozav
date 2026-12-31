package ro.uvt.info.storyboard.observer;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("unit")
class SseObserverUnitTests {

    private static class FakeEmitter extends SseEmitter {

        private final boolean disconnected;
        private int sent;

        FakeEmitter(boolean disconnected) {
            super(0L);
            this.disconnected = disconnected;
        }

        @Override
        public void send(SseEventBuilder event) throws IOException {
            if (disconnected) {
                throw new IOException("client left");
            }
            sent++;
        }
    }

    @Test
    void changesAreSentToTheBrowser() {
        StoryboardSubject subject = new StoryboardSubject();
        FakeEmitter emitter = new FakeEmitter(false);
        subject.attach(new SseObserver(emitter, subject));

        subject.notifyObservers("AddSceneCommand");
        assertEquals(1, emitter.sent);
        assertEquals(1, subject.observerCount());
    }

    @Test
    void disconnectedBrowserIsDetachedAndTheOthersStillReceive() {
        StoryboardSubject subject = new StoryboardSubject();
        FakeEmitter connected = new FakeEmitter(false);
        subject.attach(new SseObserver(new FakeEmitter(true), subject));
        subject.attach(new SseObserver(connected, subject));

        subject.notifyObservers("AddSceneCommand");
        assertEquals(1, subject.observerCount());
        assertEquals(1, connected.sent);
    }
}
