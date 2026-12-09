package ro.uvt.info.storyboard.controllers;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import ro.uvt.info.storyboard.observer.SseObserver;
import ro.uvt.info.storyboard.observer.Subject;

@RestController
public class EventsController {

    private final Subject subject;

    public EventsController(Subject subject) {
        this.subject = subject;
    }

    @GetMapping(path = "/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter events() {
        SseEmitter emitter = new SseEmitter(0L);
        subject.attach(new SseObserver(emitter, subject));
        return emitter;
    }
}
