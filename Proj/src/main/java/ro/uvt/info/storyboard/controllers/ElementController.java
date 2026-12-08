package ro.uvt.info.storyboard.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import ro.uvt.info.storyboard.commands.AddDialogueLineCommand;
import ro.uvt.info.storyboard.commands.AddShotCommand;
import ro.uvt.info.storyboard.commands.AddStageDirectionCommand;
import ro.uvt.info.storyboard.commands.DeleteElementCommand;
import ro.uvt.info.storyboard.dto.DialogueRequest;
import ro.uvt.info.storyboard.dto.ElementView;
import ro.uvt.info.storyboard.dto.ShotRequest;
import ro.uvt.info.storyboard.dto.TextRequest;
import ro.uvt.info.storyboard.executors.CommandExecutor;

@RestController
public class ElementController {

    private final CommandExecutor executor;

    public ElementController(CommandExecutor executor) {
        this.executor = executor;
    }

    @PostMapping("/scenes/{sceneId}/directions")
    public ResponseEntity<ElementView> addDirection(@PathVariable Long sceneId, @RequestBody TextRequest request) {
        return created(executor.execute(new AddStageDirectionCommand(sceneId, request.text())));
    }

    @PostMapping("/scenes/{sceneId}/dialogue")
    public ResponseEntity<ElementView> addDialogue(@PathVariable Long sceneId, @RequestBody DialogueRequest request) {
        return created(executor.execute(new AddDialogueLineCommand(sceneId, request.text(), request.castMemberId())));
    }

    @PostMapping("/scenes/{sceneId}/shots")
    public ResponseEntity<ElementView> addShot(@PathVariable Long sceneId, @RequestBody ShotRequest request) {
        return created(executor.execute(new AddShotCommand(sceneId, request.title(), request.durationSec())));
    }

    @DeleteMapping("/elements/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        executor.execute(new DeleteElementCommand(id));
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<ElementView> created(ElementView view) {
        return ResponseEntity.status(HttpStatus.CREATED).body(view);
    }
}
