package ro.uvt.info.storyboard.controllers;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ro.uvt.info.storyboard.commands.CreateFilmCommand;
import ro.uvt.info.storyboard.commands.DeleteFilmCommand;
import ro.uvt.info.storyboard.commands.ExportFilmCommand;
import ro.uvt.info.storyboard.commands.GetAllFilmsCommand;
import ro.uvt.info.storyboard.commands.GetFilmTreeCommand;
import ro.uvt.info.storyboard.commands.GetStoryboardCommand;
import ro.uvt.info.storyboard.commands.GetSummaryCommand;
import ro.uvt.info.storyboard.commands.ImportFilmCommand;
import ro.uvt.info.storyboard.dto.FilmExport;
import ro.uvt.info.storyboard.dto.FilmInfo;
import ro.uvt.info.storyboard.dto.FilmRequest;
import ro.uvt.info.storyboard.dto.FilmSummary;
import ro.uvt.info.storyboard.dto.FilmTree;
import ro.uvt.info.storyboard.dto.StoryboardView;
import ro.uvt.info.storyboard.executors.CommandExecutor;

import java.util.List;

@RestController
@RequestMapping("/films")
public class FilmController {

    private final CommandExecutor executor;

    public FilmController(CommandExecutor executor) {
        this.executor = executor;
    }

    @PostMapping
    public ResponseEntity<FilmInfo> create(@RequestBody FilmRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(executor.execute(new CreateFilmCommand(request)));
    }

    @GetMapping
    public List<FilmInfo> getAll() {
        return executor.execute(new GetAllFilmsCommand());
    }

    @GetMapping("/{id}")
    public FilmTree get(@PathVariable Long id) {
        return executor.execute(new GetFilmTreeCommand(id));
    }

    @GetMapping("/{id}/summary")
    public FilmSummary summary(@PathVariable Long id) {
        return executor.execute(new GetSummaryCommand(id));
    }

    @GetMapping("/{id}/storyboard")
    public StoryboardView storyboard(@PathVariable Long id) {
        return executor.execute(new GetStoryboardCommand(id));
    }

    @GetMapping("/{id}/export")
    public ResponseEntity<FilmExport> export(@PathVariable Long id) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"film-" + id + ".json\"")
                .body(executor.execute(new ExportFilmCommand(id)));
    }

    @PostMapping("/import")
    public ResponseEntity<FilmInfo> importFilm(@RequestBody FilmExport data) {
        return ResponseEntity.status(HttpStatus.CREATED).body(executor.execute(new ImportFilmCommand(data)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        executor.execute(new DeleteFilmCommand(id));
        return ResponseEntity.noContent().build();
    }
}
