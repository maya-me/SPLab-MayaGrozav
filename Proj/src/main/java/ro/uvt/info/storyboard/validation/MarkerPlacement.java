package ro.uvt.info.storyboard.validation;

import ro.uvt.info.storyboard.model.CastMember;
import ro.uvt.info.storyboard.model.Film;
import ro.uvt.info.storyboard.model.Prop;
import ro.uvt.info.storyboard.model.Shot;

public record MarkerPlacement(Film film, Shot shot, Prop prop, CastMember castMember, int x, int y) {
}
