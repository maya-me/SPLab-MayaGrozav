package ro.uvt.info.storyboard.visitors;

import ro.uvt.info.storyboard.dto.CastSummary;
import ro.uvt.info.storyboard.model.CastMember;
import ro.uvt.info.storyboard.model.DialogueLine;
import ro.uvt.info.storyboard.model.Film;
import ro.uvt.info.storyboard.model.Marker;
import ro.uvt.info.storyboard.model.Scene;
import ro.uvt.info.storyboard.model.Shot;
import ro.uvt.info.storyboard.model.StoryVisitor;

import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class CastVisitor implements StoryVisitor {

    private static class Tally {
        private int lines;
        private final Set<Shot> shots = Collections.newSetFromMap(new IdentityHashMap<>());
        private final Set<Scene> scenes = new LinkedHashSet<>();
    }

    private final Map<CastMember, Tally> tallies = new LinkedHashMap<>();
    private Scene currentScene;
    private Shot currentShot;

    @Override
    public void visitFilm(Film film) {
        film.getCastMembers().stream()
                .sorted(Comparator.comparing(CastMember::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(member -> tallies.put(member, new Tally()));
    }

    @Override
    public void visitScene(Scene scene) {
        currentScene = scene;
    }

    @Override
    public void visitShot(Shot shot) {
        currentShot = shot;
    }

    @Override
    public void visitDialogueLine(DialogueLine line) {
        if (line.getCastMember() != null) {
            Tally tally = tallyOf(line.getCastMember());
            tally.lines++;
            tally.shots.add(currentShot);
            tally.scenes.add(currentScene);
        }
    }

    @Override
    public void visitMarker(Marker marker) {
        if (marker.getCastMember() != null) {
            Tally tally = tallyOf(marker.getCastMember());
            tally.shots.add(currentShot);
            tally.scenes.add(currentScene);
        }
    }

    public List<CastSummary> getResult() {
        return tallies.entrySet().stream()
                .map(entry -> new CastSummary(entry.getKey().getId(), entry.getKey().getName(),
                        entry.getValue().lines, entry.getValue().shots.size(),
                        entry.getValue().scenes.stream().map(Scene::getTitle).toList()))
                .toList();
    }

    private Tally tallyOf(CastMember member) {
        return tallies.computeIfAbsent(member, m -> new Tally());
    }
}
