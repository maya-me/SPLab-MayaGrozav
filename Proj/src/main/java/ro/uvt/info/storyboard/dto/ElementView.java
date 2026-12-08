package ro.uvt.info.storyboard.dto;

public record ElementView(Long id, String type, String text, String title, Integer durationSec,
                          Long castMemberId, String castMemberName, Boolean hasSketch) {
}
