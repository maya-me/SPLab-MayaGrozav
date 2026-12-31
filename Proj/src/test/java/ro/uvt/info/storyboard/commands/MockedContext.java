package ro.uvt.info.storyboard.commands;

import org.springframework.test.util.ReflectionTestUtils;
import ro.uvt.info.storyboard.persistence.CastMemberRepository;
import ro.uvt.info.storyboard.persistence.DialogueLineRepository;
import ro.uvt.info.storyboard.persistence.FilmRepository;
import ro.uvt.info.storyboard.persistence.MarkerRepository;
import ro.uvt.info.storyboard.persistence.PropRepository;
import ro.uvt.info.storyboard.persistence.SceneRepository;
import ro.uvt.info.storyboard.persistence.ShotRepository;
import ro.uvt.info.storyboard.persistence.ShotTextRepository;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MockedContext {

    final FilmRepository films = mock(FilmRepository.class);
    final SceneRepository scenes = mock(SceneRepository.class);
    final ShotRepository shots = mock(ShotRepository.class);
    final ShotTextRepository texts = mock(ShotTextRepository.class);
    final DialogueLineRepository dialogueLines = mock(DialogueLineRepository.class);
    final PropRepository props = mock(PropRepository.class);
    final CastMemberRepository castMembers = mock(CastMemberRepository.class);
    final MarkerRepository markers = mock(MarkerRepository.class);
    final CommandContext context =
            new CommandContext(films, scenes, shots, texts, dialogueLines, props, castMembers, markers);

    MockedContext() {
        when(films.save(any())).thenAnswer(call -> call.getArgument(0));
        when(scenes.save(any())).thenAnswer(call -> call.getArgument(0));
        when(shots.save(any())).thenAnswer(call -> call.getArgument(0));
        when(texts.save(any())).thenAnswer(call -> call.getArgument(0));
        when(props.save(any())).thenAnswer(call -> call.getArgument(0));
        when(castMembers.save(any())).thenAnswer(call -> call.getArgument(0));
        when(markers.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    static <T> T withId(T entity, long id) {
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }
}
