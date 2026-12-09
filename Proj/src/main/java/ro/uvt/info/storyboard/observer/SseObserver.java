package ro.uvt.info.storyboard.observer;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;

public class SseObserver implements Observer {

    private final SseEmitter emitter;
    private final Subject subject;

    public SseObserver(SseEmitter emitter, Subject subject) {
        this.emitter = emitter;
        this.subject = subject;
        emitter.onCompletion(() -> subject.detach(this));
        emitter.onTimeout(() -> subject.detach(this));
        emitter.onError(e -> subject.detach(this));
    }

    @Override
    public void update(String change) {
        try {
            emitter.send(SseEmitter.event().name("changed").data(change));
        } catch (IOException | IllegalStateException e) {
            subject.detach(this);
            emitter.completeWithError(e);
        }
    }
}
