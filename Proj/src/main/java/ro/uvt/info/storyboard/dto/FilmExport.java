package ro.uvt.info.storyboard.dto;

import ro.uvt.info.storyboard.model.PropType;

import java.math.BigDecimal;
import java.util.List;

public record FilmExport(int version, String title, String description, BigDecimal budgetCap,
                         List<PropExport> props, List<CastExport> cast, List<SceneExport> scenes) {

    public record PropExport(int key, String title, String details, BigDecimal price, PropType type) {
    }

    public record CastExport(int key, String name) {
    }

    public record SceneExport(String title, String description, List<ShotExport> shots) {
    }

    public record ShotExport(String title, int durationSec, String sketchBits, List<TextExport> texts,
                             List<MarkerExport> markers) {
    }

    public record TextExport(String type, String text, Integer castKey) {
    }

    public record MarkerExport(int x, int y, Integer propKey, Integer castKey) {
    }
}
