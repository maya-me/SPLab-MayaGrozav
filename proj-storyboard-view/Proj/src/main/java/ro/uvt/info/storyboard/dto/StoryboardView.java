package ro.uvt.info.storyboard.dto;

import java.util.List;

public record StoryboardView(Long filmId, String filmTitle, int totalFrames, List<StoryboardScene> scenes) {
}
