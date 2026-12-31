package ro.uvt.info.storyboard.commands;

import ro.uvt.info.storyboard.dto.FilmExport;
import ro.uvt.info.storyboard.dto.FilmExport.CastExport;
import ro.uvt.info.storyboard.dto.FilmExport.MarkerExport;
import ro.uvt.info.storyboard.dto.FilmExport.PropExport;
import ro.uvt.info.storyboard.dto.FilmExport.SceneExport;
import ro.uvt.info.storyboard.dto.FilmExport.ShotExport;
import ro.uvt.info.storyboard.dto.FilmExport.TextExport;
import ro.uvt.info.storyboard.dto.FilmInfo;
import ro.uvt.info.storyboard.dto.TreeMapper;
import ro.uvt.info.storyboard.errors.BadRequestException;
import ro.uvt.info.storyboard.model.CastMember;
import ro.uvt.info.storyboard.model.DialogueLine;
import ro.uvt.info.storyboard.model.Film;
import ro.uvt.info.storyboard.model.Marker;
import ro.uvt.info.storyboard.model.Prop;
import ro.uvt.info.storyboard.model.Scene;
import ro.uvt.info.storyboard.model.Shot;
import ro.uvt.info.storyboard.model.ShotText;
import ro.uvt.info.storyboard.model.Sketch;
import ro.uvt.info.storyboard.model.StageDirection;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ImportFilmCommand implements Command<FilmInfo> {

    private final FilmExport data;

    public ImportFilmCommand(FilmExport data) {
        this.data = data;
    }

    @Override
    public FilmInfo execute(CommandContext context) {
        if (data == null) {
            throw new BadRequestException("film data is missing");
        }
        BigDecimal cap = data.budgetCap();
        if (cap != null && cap.signum() < 0) {
            throw new BadRequestException("budgetCap must not be negative");
        }
        Film film = context.films().save(new Film(Validation.requireText(data.title(), "title"),
                Validation.optionalText(data.description(), "description"), Validation.checkAmount(cap, "budgetCap")));

        Map<Integer, Prop> props = new HashMap<>();
        for (PropExport item : listOf(data.props())) {
            if (item.price() == null || item.price().signum() < 0 || item.type() == null) {
                throw new BadRequestException("prop '" + item.title() + "' needs a price and a type");
            }
            Prop prop = context.props().save(new Prop(Validation.requireText(item.title(), "prop title"),
                    Validation.optionalText(item.details(), "prop details"),
                    Validation.checkAmount(item.price(), "prop price"), item.type()));
            film.addProp(prop);
            props.put(item.key(), prop);
        }

        Map<Integer, CastMember> cast = new HashMap<>();
        for (CastExport item : listOf(data.cast())) {
            CastMember member = context.castMembers().save(new CastMember(Validation.requireText(item.name(), "cast name")));
            film.addCastMember(member);
            cast.put(item.key(), member);
        }

        for (SceneExport sceneData : listOf(data.scenes())) {
            Scene scene = context.scenes().save(new Scene(Validation.requireText(sceneData.title(), "scene title"),
                    Validation.optionalText(sceneData.description(), "scene description")));
            film.add(scene);
            for (ShotExport shotData : listOf(sceneData.shots())) {
                scene.add(importShot(context, shotData, props, cast));
            }
        }
        return TreeMapper.toInfo(film);
    }

    private Shot importShot(CommandContext context, ShotExport data, Map<Integer, Prop> props,
                            Map<Integer, CastMember> cast) {
        if (data.durationSec() <= 0) {
            throw new BadRequestException("shot '" + data.title() + "' needs a positive duration");
        }
        Shot shot = context.shots().save(new Shot(Validation.requireText(data.title(), "shot title"), data.durationSec()));
        if (data.sketchBits() != null) {
            try {
                shot.setSketch(Sketch.fromBase64(data.sketchBits()));
            } catch (IllegalArgumentException e) {
                throw new BadRequestException(e.getMessage());
            }
        }
        for (TextExport textData : listOf(data.texts())) {
            String text = Validation.requireText(textData.text(), "text", Validation.MAX_TEXT);
            ShotText shotText;
            if ("DIRECTION".equals(textData.type())) {
                shotText = new StageDirection(text);
            } else if ("DIALOGUE".equals(textData.type())) {
                shotText = new DialogueLine(text, textData.castKey() == null ? null : find(cast, textData.castKey(), "cast"));
            } else {
                throw new BadRequestException("unknown text type " + textData.type());
            }
            shot.addText(context.texts().save(shotText));
        }
        for (MarkerExport markerData : listOf(data.markers())) {
            if ((markerData.propKey() == null) == (markerData.castKey() == null)) {
                throw new BadRequestException("a marker needs exactly one of propKey or castKey");
            }
            if (markerData.x() < 0 || markerData.x() >= Sketch.WIDTH || markerData.y() < 0 || markerData.y() >= Sketch.HEIGHT) {
                throw new BadRequestException("marker (" + markerData.x() + ", " + markerData.y() + ") is outside the grid");
            }
            Prop prop = markerData.propKey() == null ? null : find(props, markerData.propKey(), "prop");
            CastMember member = markerData.castKey() == null ? null : find(cast, markerData.castKey(), "cast");
            shot.addMarker(context.markers().save(new Marker(markerData.x(), markerData.y(), prop, member)));
        }
        return shot;
    }

    private static <T> T find(Map<Integer, T> items, Integer key, String kind) {
        T item = items.get(key);
        if (item == null) {
            throw new BadRequestException("unknown " + kind + " key " + key);
        }
        return item;
    }

    private static <T> List<T> listOf(List<T> items) {
        return items == null ? List.of() : items;
    }
}
