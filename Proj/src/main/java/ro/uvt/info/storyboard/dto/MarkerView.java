package ro.uvt.info.storyboard.dto;

public record MarkerView(Long id, int x, int y, Long propId, String propTitle, Long castMemberId,
                         String castMemberName) {
}
