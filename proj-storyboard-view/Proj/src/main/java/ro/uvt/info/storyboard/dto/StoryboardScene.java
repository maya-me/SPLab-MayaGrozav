package ro.uvt.info.storyboard.dto;

import java.util.List;

public record StoryboardScene(Long sceneId, int number, String title, String description,
                              List<StoryboardFrame> frames, List<FrameText> texts) {
}
