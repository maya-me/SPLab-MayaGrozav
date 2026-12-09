package ro.uvt.info.storyboard.visitors;

import ro.uvt.info.storyboard.dto.MarkerView;
import ro.uvt.info.storyboard.dto.StoryboardFrame;
import ro.uvt.info.storyboard.dto.StoryboardScene;
import ro.uvt.info.storyboard.dto.StoryboardView;
import ro.uvt.info.storyboard.dto.TextView;
import ro.uvt.info.storyboard.dto.TreeMapper;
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
        private final List<TextView> texts = new ArrayList<>();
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

        private SceneBuilder(Scene scene, int number) {
            this.scene = scene;
            this.number = number;
        }

        private StoryboardScene build() {
            return new StoryboardScene(scene.getId(), number, scene.getTitle(), scene.getDescription(),
                    frames.stream().map(FrameBuilder::build).toList());
        }
    }

    private final List<SceneBuilder> scenes = new ArrayList<>();
    private Film film;
    private FrameBuilder currentFrame;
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
        SceneBuilder scene = scenes.get(scenes.size() - 1);
        frameCount++;
        currentFrame = new FrameBuilder(shot, frameCount, scene.frames.size() + 1);
        scene.frames.add(currentFrame);
    }

    @Override
    public void visitStageDirection(StageDirection direction) {
        currentFrame.texts.add(TreeMapper.toView(direction));
    }

    @Override
    public void visitDialogueLine(DialogueLine line) {
        currentFrame.texts.add(TreeMapper.toView(line));
        if (line.getCastMember() != null) {
            currentFrame.cast.add(line.getCastMember().getName());
        }
    }

    @Override
    public void visitMarker(Marker marker) {
        currentFrame.markers.add(TreeMapper.toView(marker));
        if (marker.getCastMember() != null) {
            currentFrame.cast.add(marker.getCastMember().getName());
        }
        if (marker.getProp() != null) {
            currentFrame.props.merge(marker.getProp().getTitle(), 1, Integer::sum);
        }
    }

    public StoryboardView getResult() {
        return new StoryboardView(film.getId(), film.getTitle(), frameCount,
                scenes.stream().map(SceneBuilder::build).toList());
    }
}
