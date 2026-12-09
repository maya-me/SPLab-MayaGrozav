package ro.uvt.info.storyboard.visitors;

import ro.uvt.info.storyboard.dto.FilmExport;
import ro.uvt.info.storyboard.dto.FilmExport.CastExport;
import ro.uvt.info.storyboard.dto.FilmExport.MarkerExport;
import ro.uvt.info.storyboard.dto.FilmExport.PropExport;
import ro.uvt.info.storyboard.dto.FilmExport.SceneExport;
import ro.uvt.info.storyboard.dto.FilmExport.ShotExport;
import ro.uvt.info.storyboard.dto.FilmExport.TextExport;
import ro.uvt.info.storyboard.model.CastMember;
import ro.uvt.info.storyboard.model.DialogueLine;
import ro.uvt.info.storyboard.model.Film;
import ro.uvt.info.storyboard.model.Marker;
import ro.uvt.info.storyboard.model.Prop;
import ro.uvt.info.storyboard.model.Scene;
import ro.uvt.info.storyboard.model.Shot;
import ro.uvt.info.storyboard.model.Sketch;
import ro.uvt.info.storyboard.model.StageDirection;
import ro.uvt.info.storyboard.model.StoryVisitor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public class ExportVisitor implements StoryVisitor {

    public static final int VERSION = 1;

    private static class SceneBuilder {
        private final Scene scene;
        private final List<ShotBuilder> shots = new ArrayList<>();

        private SceneBuilder(Scene scene) {
            this.scene = scene;
        }
    }

    private static class ShotBuilder {
        private final Shot shot;
        private String sketchBits;
        private final List<TextExport> texts = new ArrayList<>();
        private final List<MarkerExport> markers = new ArrayList<>();

        private ShotBuilder(Shot shot) {
            this.shot = shot;
        }
    }

    private final Map<Prop, Integer> propKeys = new IdentityHashMap<>();
    private final Map<CastMember, Integer> castKeys = new IdentityHashMap<>();
    private final List<PropExport> props = new ArrayList<>();
    private final List<CastExport> cast = new ArrayList<>();
    private final List<SceneBuilder> scenes = new ArrayList<>();
    private Film film;
    private ShotBuilder currentShot;

    @Override
    public void visitFilm(Film film) {
        this.film = film;
        film.getProps().stream()
                .sorted(Comparator.comparing(Prop::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(prop -> {
                    int key = props.size() + 1;
                    propKeys.put(prop, key);
                    props.add(new PropExport(key, prop.getTitle(), prop.getDetails(), prop.getPrice(), prop.getType()));
                });
        film.getCastMembers().stream()
                .sorted(Comparator.comparing(CastMember::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(member -> {
                    int key = cast.size() + 1;
                    castKeys.put(member, key);
                    cast.add(new CastExport(key, member.getName()));
                });
    }

    @Override
    public void visitScene(Scene scene) {
        scenes.add(new SceneBuilder(scene));
    }

    @Override
    public void visitShot(Shot shot) {
        currentShot = new ShotBuilder(shot);
        scenes.get(scenes.size() - 1).shots.add(currentShot);
    }

    @Override
    public void visitStageDirection(StageDirection direction) {
        currentShot.texts.add(new TextExport("DIRECTION", direction.getText(), null));
    }

    @Override
    public void visitDialogueLine(DialogueLine line) {
        Integer castKey = line.getCastMember() == null ? null : castKeys.get(line.getCastMember());
        currentShot.texts.add(new TextExport("DIALOGUE", line.getText(), castKey));
    }

    @Override
    public void visitSketch(Sketch sketch) {
        currentShot.sketchBits = sketch.getBits();
    }

    @Override
    public void visitMarker(Marker marker) {
        Integer propKey = marker.getProp() == null ? null : propKeys.get(marker.getProp());
        Integer castKey = marker.getCastMember() == null ? null : castKeys.get(marker.getCastMember());
        currentShot.markers.add(new MarkerExport(marker.getX(), marker.getY(), propKey, castKey));
    }

    public FilmExport getResult() {
        List<SceneExport> sceneExports = scenes.stream()
                .map(scene -> new SceneExport(scene.scene.getTitle(), scene.scene.getDescription(),
                        scene.shots.stream()
                                .map(shot -> new ShotExport(shot.shot.getTitle(), shot.shot.getDurationSec(),
                                        shot.sketchBits, List.copyOf(shot.texts), List.copyOf(shot.markers)))
                                .toList()))
                .toList();
        return new FilmExport(VERSION, film.getTitle(), film.getDescription(), film.getBudgetCap(),
                List.copyOf(props), List.copyOf(cast), sceneExports);
    }
}
