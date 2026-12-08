package ro.uvt.info.storyboard.dto;

import java.util.List;

public record CastSummary(Long castMemberId, String name, int lines, int shots, List<String> scenes) {
}
