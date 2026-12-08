package ro.uvt.info.storyboard.model;

public interface StoryVisitor {

    default void visitFilm(Film film) {
    }

    default void visitScene(Scene scene) {
    }

    default void visitStageDirection(StageDirection direction) {
    }

    default void visitDialogueLine(DialogueLine line) {
    }

    default void visitShot(Shot shot) {
    }

    default void visitSketch(Sketch sketch) {
    }

    default void visitMarker(Marker marker) {
    }
}
