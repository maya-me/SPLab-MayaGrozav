package ro.uvt.info.storyboard.dto;

import java.util.List;

public record RuntimeSummary(int totalSec, List<SceneRuntime> scenes) {
}
