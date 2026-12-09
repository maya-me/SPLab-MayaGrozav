package ro.uvt.info.storyboard.dto;

import java.util.List;

public record StoryboardFrame(Long shotId, int number, int numberInScene, String title, int durationSec,
                              String sketchBits, List<MarkerView> markers, List<TextView> texts,
                              List<String> cast, List<String> props) {
}
