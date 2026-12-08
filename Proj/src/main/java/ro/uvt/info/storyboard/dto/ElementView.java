package ro.uvt.info.storyboard.dto;

import java.util.List;

public record ElementView(Long id, String type, String text, String title, Integer durationSec,
                          Long castMemberId, String castMemberName, Boolean hasSketch,
                          List<MarkerView> markers) {
}
