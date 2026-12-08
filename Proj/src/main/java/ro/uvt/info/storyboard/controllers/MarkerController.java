package ro.uvt.info.storyboard.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import ro.uvt.info.storyboard.commands.AddMarkerCommand;
import ro.uvt.info.storyboard.commands.DeleteMarkerCommand;
import ro.uvt.info.storyboard.commands.GetMarkersCommand;
import ro.uvt.info.storyboard.dto.MarkerRequest;
import ro.uvt.info.storyboard.dto.MarkerView;
import ro.uvt.info.storyboard.executors.CommandExecutor;

import java.util.List;

@RestController
public class MarkerController {

    private final CommandExecutor executor;

    public MarkerController(CommandExecutor executor) {
        this.executor = executor;
    }

    @PostMapping("/shots/{shotId}/markers")
    public ResponseEntity<MarkerView> add(@PathVariable Long shotId, @RequestBody MarkerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(executor.execute(new AddMarkerCommand(shotId, request)));
    }

    @GetMapping("/shots/{shotId}/markers")
    public List<MarkerView> getAll(@PathVariable Long shotId) {
        return executor.execute(new GetMarkersCommand(shotId));
    }

    @DeleteMapping("/markers/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        executor.execute(new DeleteMarkerCommand(id));
        return ResponseEntity.noContent().build();
    }
}
