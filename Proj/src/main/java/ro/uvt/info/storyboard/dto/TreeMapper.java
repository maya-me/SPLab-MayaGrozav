package ro.uvt.info.storyboard.dto;

import ro.uvt.info.storyboard.model.CastMember;
import ro.uvt.info.storyboard.model.DialogueLine;
import ro.uvt.info.storyboard.model.Film;
import ro.uvt.info.storyboard.model.Marker;
import ro.uvt.info.storyboard.model.Prop;
import ro.uvt.info.storyboard.model.Scene;
import ro.uvt.info.storyboard.model.Shot;
import ro.uvt.info.storyboard.model.ShotText;
import ro.uvt.info.storyboard.model.Sketch;
import ro.uvt.info.storyboard.model.StageDirection;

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
                scene.getShots().stream().map(TreeMapper::toView).toList());
    }

    public static ShotView toView(Shot shot) {
        return new ShotView(shot.getId(), shot.getTitle(), shot.getDurationSec(), shot.getSketch() != null,
                shot.getTexts().stream().map(TreeMapper::toView).toList(),
                shot.getMarkers().stream().map(TreeMapper::toView).toList());
    }

    public static TextView toView(ShotText text) {
        if (text instanceof StageDirection direction) {
            return new TextView(direction.getId(), "DIRECTION", direction.getText(), null, null);
        }
        if (text instanceof DialogueLine line) {
            CastMember member = line.getCastMember();
            return new TextView(line.getId(), "DIALOGUE", line.getText(),
                    member == null ? null : member.getId(), member == null ? null : member.getName());
        }
        throw new IllegalStateException("Unknown text type: " + text.getClass().getSimpleName());
    }

    public static MarkerView toView(Marker marker) {
        Prop prop = marker.getProp();
        CastMember member = marker.getCastMember();
        return new MarkerView(marker.getId(), marker.getX(), marker.getY(),
                prop == null ? null : prop.getId(), prop == null ? null : prop.getTitle(),
                member == null ? null : member.getId(), member == null ? null : member.getName());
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
}
