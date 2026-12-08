package ro.uvt.info.storyboard.dto;

import ro.uvt.info.storyboard.model.CastMember;
import ro.uvt.info.storyboard.model.DialogueLine;
import ro.uvt.info.storyboard.model.Film;
import ro.uvt.info.storyboard.model.Marker;
import ro.uvt.info.storyboard.model.Prop;
import ro.uvt.info.storyboard.model.Scene;
import ro.uvt.info.storyboard.model.Shot;
import ro.uvt.info.storyboard.model.Sketch;
import ro.uvt.info.storyboard.model.StageDirection;
import ro.uvt.info.storyboard.model.StoryElement;

public final class TreeMapper {

    private TreeMapper() {
    }

    public static FilmInfo toInfo(Film film) {
        return new FilmInfo(film.getId(), film.getTitle(), film.getDescription(), film.getBudgetCap());
    }

    public static FilmTree toTree(Film film) {
        return new FilmTree(film.getId(), film.getTitle(), film.getDescription(), film.getBudgetCap(),
                film.getScenes().stream().map(TreeMapper::toTree).toList());
    }

    public static SceneTree toTree(Scene scene) {
        return new SceneTree(scene.getId(), scene.getTitle(), scene.getDescription(),
                scene.getElements().stream().map(TreeMapper::toView).toList());
    }

    public static ElementView toView(StoryElement element) {
        if (element instanceof StageDirection direction) {
            return new ElementView(direction.getId(), "DIRECTION", direction.getText(), null, null, null, null, null, null);
        }
        if (element instanceof DialogueLine line) {
            CastMember member = line.getCastMember();
            return new ElementView(line.getId(), "DIALOGUE", line.getText(), null, null,
                    member == null ? null : member.getId(), member == null ? null : member.getName(), null, null);
        }
        if (element instanceof Shot shot) {
            return new ElementView(shot.getId(), "SHOT", null, shot.getTitle(), shot.getDurationSec(), null, null,
                    shot.getSketch() != null, shot.getMarkers().stream().map(TreeMapper::toView).toList());
        }
        throw new IllegalStateException("Unknown element type: " + element.getClass().getSimpleName());
    }

    public static PropInfo toInfo(Prop prop) {
        return new PropInfo(prop.getId(), prop.getTitle(), prop.getDetails(), prop.getPrice(), prop.getType());
    }

    public static CastMemberInfo toInfo(CastMember member) {
        return new CastMemberInfo(member.getId(), member.getName());
    }

    public static SketchView toView(Long shotId, Sketch sketch) {
        return new SketchView(shotId, Sketch.WIDTH, Sketch.HEIGHT, sketch.getBits(), sketch.blackCellCount());
    }

    public static MarkerView toView(Marker marker) {
        Prop prop = marker.getProp();
        CastMember member = marker.getCastMember();
        return new MarkerView(marker.getId(), marker.getX(), marker.getY(),
                prop == null ? null : prop.getId(), prop == null ? null : prop.getTitle(),
                member == null ? null : member.getId(), member == null ? null : member.getName());
    }
}
