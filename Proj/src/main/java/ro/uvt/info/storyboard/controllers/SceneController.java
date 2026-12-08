package ro.uvt.info.storyboard.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import ro.uvt.info.storyboard.commands.AddSceneCommand;
import ro.uvt.info.storyboard.commands.DeleteSceneCommand;
import ro.uvt.info.storyboard.commands.GetSceneCommand;
import ro.uvt.info.storyboard.dto.SceneRequest;
import ro.uvt.info.storyboard.dto.SceneTree;
import ro.uvt.info.storyboard.executors.CommandExecutor;

@RestController
public class SceneController {

    private final CommandExecutor executor;

    public SceneController(CommandExecutor executor) {
        this.executor = executor;
    }

    @PostMapping("/films/{filmId}/scenes")
    public ResponseEntity<SceneTree> create(@PathVariable Long filmId, @RequestBody SceneRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(executor.execute(new AddSceneCommand(filmId, request)));
    }

    @GetMapping("/scenes/{id}")
    public SceneTree get(@PathVariable Long id) {
        return executor.execute(new GetSceneCommand(id));
    }

    @DeleteMapping("/scenes/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        executor.execute(new DeleteSceneCommand(id));
        return ResponseEntity.noContent().build();
    }
}
