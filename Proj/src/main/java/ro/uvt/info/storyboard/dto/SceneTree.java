package ro.uvt.info.storyboard.dto;

import java.util.List;

public record SceneTree(Long id, String title, String description, List<ElementView> elements) {
}
