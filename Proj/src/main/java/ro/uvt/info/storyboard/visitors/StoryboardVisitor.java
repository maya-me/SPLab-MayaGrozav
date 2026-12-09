package ro.uvt.info.storyboard.visitors;

import ro.uvt.info.storyboard.dto.FrameText;
import ro.uvt.info.storyboard.dto.MarkerView;
import ro.uvt.info.storyboard.dto.StoryboardFrame;
import ro.uvt.info.storyboard.dto.StoryboardScene;
import ro.uvt.info.storyboard.dto.StoryboardView;
import ro.uvt.info.storyboard.dto.TreeMapper;
import ro.uvt.info.storyboard.model.CastMember;
import ro.uvt.info.storyboard.model.DialogueLine;
import ro.uvt.info.storyboard.model.Film;
import ro.uvt.info.storyboard.model.Marker;
import ro.uvt.info.storyboard.model.Scene;
import ro.uvt.info.storyboard.model.Shot;
import ro.uvt.info.storyboard.model.StageDirection;
import ro.uvt.info.storyboard.model.StoryVisitor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class StoryboardVisitor implements StoryVisitor {

    private static class FrameBuilder {
        private final Shot shot;
        private final int number;
        private final int numberInScene;
        private final List<MarkerView> markers = new ArrayList<>();
        private final List<FrameText> texts = new ArrayList<>();
        private final Set<String> cast = new LinkedHashSet<>();
        private final Map<String, Integer> props = new LinkedHashMap<>();

        private FrameBuilder(Shot shot, int number, int numberInScene) {
            this.shot = shot;
            this.number = number;
            this.numberInScene = numberInScene;
        }

        private StoryboardFrame build() {
            List<String> propLabels = props.entrySet().stream()
                    .map(entry -> entry.getValue() > 1 ? entry.getKey() + " ×" + entry.getValue() : entry.getKey())
                    .toList();
            String bits = shot.getSketch() == null ? null : shot.getSketch().getBits();
            return new StoryboardFrame(shot.getId(), number, numberInScene, shot.getTitle(), shot.getDurationSec(),
                    bits, List.copyOf(markers), List.copyOf(texts), List.copyOf(cast), propLabels);
        }
    }

    private static class SceneBuilder {
        private final Scene scene;
        private final int number;
        private final List<FrameBuilder> frames = new ArrayList<>();
        private final List<FrameText> pendingTexts = new ArrayList<>();

        private SceneBuilder(Scene scene, int number) {
            this.scene = scene;
            this.number = number;
        }

        private FrameBuilder lastFrame() {
            return frames.isEmpty() ? null : frames.get(frames.size() - 1);
        }

        private StoryboardScene build() {
            List<FrameText> sceneTexts = frames.isEmpty() ? List.copyOf(pendingTexts) : List.of();
            return new StoryboardScene(scene.getId(), number, scene.getTitle(), scene.getDescription(),
                    frames.stream().map(FrameBuilder::build).toList(), sceneTexts);
        }
    }

    private final List<SceneBuilder> scenes = new ArrayList<>();
    private Film film;
    private int frameCount;

    @Override
    public void visitFilm(Film film) {
        this.film = film;
    }

    @Override
    public void visitScene(Scene scene) {
        scenes.add(new SceneBuilder(scene, scenes.size() + 1));
    }

    @Override
    public void visitShot(Shot shot) {
        SceneBuilder scene = currentScene();
        frameCount++;
        FrameBuilder frame = new FrameBuilder(shot, frameCount, scene.frames.size() + 1);
        if (scene.frames.isEmpty()) {
            for (FrameText text : scene.pendingTexts) {
                addText(frame, text);
            }
            scene.pendingTexts.clear();
        }
        scene.frames.add(frame);
    }

    @Override
    public void visitStageDirection(StageDirection direction) {
        attach(new FrameText("DIRECTION", direction.getText(), null));
    }

    @Override
    public void visitDialogueLine(DialogueLine line) {
        CastMember member = line.getCastMember();
        attach(new FrameText("DIALOGUE", line.getText(), member == null ? null : member.getName()));
    }

    @Override
    public void visitMarker(Marker marker) {
        FrameBuilder frame = currentScene().lastFrame();
        frame.markers.add(TreeMapper.toView(marker));
        if (marker.getCastMember() != null) {
            frame.cast.add(marker.getCastMember().getName());
        }
        if (marker.getProp() != null) {
            frame.props.merge(marker.getProp().getTitle(), 1, Integer::sum);
        }
    }

    public StoryboardView getResult() {
        return new StoryboardView(film.getId(), film.getTitle(), frameCount,
                scenes.stream().map(SceneBuilder::build).toList());
    }

    private SceneBuilder currentScene() {
        return scenes.get(scenes.size() - 1);
    }

    private void attach(FrameText text) {
        SceneBuilder scene = currentScene();
        FrameBuilder frame = scene.lastFrame();
        if (frame == null) {
            scene.pendingTexts.add(text);
        } else {
            addText(frame, text);
        }
    }

    private static void addText(FrameBuilder frame, FrameText text) {
        frame.texts.add(text);
        if (text.castMemberName() != null) {
            frame.cast.add(text.castMemberName());
        }
    }
}
