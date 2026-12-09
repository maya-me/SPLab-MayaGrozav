package ro.uvt.info.storyboard.dto;

import java.util.List;

public record ShotView(Long id, String title, int durationSec, boolean hasSketch, List<TextView> texts,
                       List<MarkerView> markers) {
}
