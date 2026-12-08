package ro.uvt.info.storyboard.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import ro.uvt.info.storyboard.commands.DeleteSketchCommand;
import ro.uvt.info.storyboard.commands.GetSketchCommand;
import ro.uvt.info.storyboard.commands.SaveSketchCommand;
import ro.uvt.info.storyboard.dto.SketchRequest;
import ro.uvt.info.storyboard.dto.SketchView;
import ro.uvt.info.storyboard.executors.CommandExecutor;

@RestController
public class SketchController {

    private final CommandExecutor executor;

    public SketchController(CommandExecutor executor) {
        this.executor = executor;
    }

    @PutMapping("/shots/{shotId}/sketch")
    public SketchView save(@PathVariable Long shotId, @RequestBody SketchRequest request) {
        return executor.execute(new SaveSketchCommand(shotId, request.bits()));
    }

    @GetMapping("/shots/{shotId}/sketch")
    public SketchView get(@PathVariable Long shotId) {
        return executor.execute(new GetSketchCommand(shotId));
    }

    @DeleteMapping("/shots/{shotId}/sketch")
    public ResponseEntity<Void> delete(@PathVariable Long shotId) {
        executor.execute(new DeleteSketchCommand(shotId));
        return ResponseEntity.noContent().build();
    }
}
