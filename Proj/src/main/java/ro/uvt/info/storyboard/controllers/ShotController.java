package ro.uvt.info.storyboard.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import ro.uvt.info.storyboard.commands.AddDialogueLineCommand;
import ro.uvt.info.storyboard.commands.AddShotCommand;
import ro.uvt.info.storyboard.commands.AddStageDirectionCommand;
import ro.uvt.info.storyboard.commands.DeleteShotCommand;
import ro.uvt.info.storyboard.commands.DeleteTextCommand;
import ro.uvt.info.storyboard.commands.GetShotCommand;
import ro.uvt.info.storyboard.dto.DialogueRequest;
import ro.uvt.info.storyboard.dto.ShotRequest;
import ro.uvt.info.storyboard.dto.ShotView;
import ro.uvt.info.storyboard.dto.TextRequest;
import ro.uvt.info.storyboard.dto.TextView;
import ro.uvt.info.storyboard.executors.CommandExecutor;

@RestController
public class ShotController {

    private final CommandExecutor executor;

    public ShotController(CommandExecutor executor) {
        this.executor = executor;
    }

    @PostMapping("/scenes/{sceneId}/shots")
    public ResponseEntity<ShotView> addShot(@PathVariable Long sceneId, @RequestBody ShotRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(executor.execute(new AddShotCommand(sceneId, request.title(), request.durationSec())));
    }

    @GetMapping("/shots/{shotId}")
    public ShotView getShot(@PathVariable Long shotId) {
        return executor.execute(new GetShotCommand(shotId));
    }

    @DeleteMapping("/shots/{shotId}")
    public ResponseEntity<Void> deleteShot(@PathVariable Long shotId) {
        executor.execute(new DeleteShotCommand(shotId));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/shots/{shotId}/directions")
    public ResponseEntity<TextView> addDirection(@PathVariable Long shotId, @RequestBody TextRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(executor.execute(new AddStageDirectionCommand(shotId, request.text())));
    }

    @PostMapping("/shots/{shotId}/dialogue")
    public ResponseEntity<TextView> addDialogue(@PathVariable Long shotId, @RequestBody DialogueRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(executor.execute(new AddDialogueLineCommand(shotId, request.text(), request.castMemberId())));
    }

    @DeleteMapping("/texts/{textId}")
    public ResponseEntity<Void> deleteText(@PathVariable Long textId) {
        executor.execute(new DeleteTextCommand(textId));
        return ResponseEntity.noContent().build();
    }
}
