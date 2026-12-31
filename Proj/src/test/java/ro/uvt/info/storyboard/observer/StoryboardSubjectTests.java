package ro.uvt.info.storyboard.observer;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("unit")
class StoryboardSubjectTests {

    @Test
    void attachedObserversReceiveChanges() {
        StoryboardSubject subject = new StoryboardSubject();
        List<String> first = new ArrayList<>();
        List<String> second = new ArrayList<>();
        subject.attach(first::add);
        subject.attach(second::add);

        subject.notifyObservers("AddSceneCommand");

        assertEquals(List.of("AddSceneCommand"), first);
        assertEquals(List.of("AddSceneCommand"), second);
    }

    @Test
    void detachedObserverReceivesNothing() {
        StoryboardSubject subject = new StoryboardSubject();
        List<String> received = new ArrayList<>();
        Observer observer = received::add;
        subject.attach(observer);
        subject.detach(observer);

        subject.notifyObservers("AddSceneCommand");

        assertEquals(List.of(), received);
        assertEquals(0, subject.observerCount());
    }

    @Test
    void observerCanDetachItselfWhileBeingNotified() {
        StoryboardSubject subject = new StoryboardSubject();
        List<String> received = new ArrayList<>();
        subject.attach(new Observer() {
            @Override
            public void update(String change) {
                subject.detach(this);
            }
        });
        subject.attach(received::add);

        subject.notifyObservers("first");
        subject.notifyObservers("second");

        assertEquals(List.of("first", "second"), received);
        assertEquals(1, subject.observerCount());
    }
}
