package ro.uvt.info.storyboard.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import ro.uvt.info.storyboard.commands.AddCastMemberCommand;
import ro.uvt.info.storyboard.commands.AddPropCommand;
import ro.uvt.info.storyboard.commands.DeleteCastMemberCommand;
import ro.uvt.info.storyboard.commands.DeletePropCommand;
import ro.uvt.info.storyboard.commands.GetCastCommand;
import ro.uvt.info.storyboard.commands.GetPropsCommand;
import ro.uvt.info.storyboard.dto.CastMemberInfo;
import ro.uvt.info.storyboard.dto.CastMemberRequest;
import ro.uvt.info.storyboard.dto.PropInfo;
import ro.uvt.info.storyboard.dto.PropRequest;
import ro.uvt.info.storyboard.executors.CommandExecutor;

import java.util.List;

@RestController
public class CatalogController {

    private final CommandExecutor executor;

    public CatalogController(CommandExecutor executor) {
        this.executor = executor;
    }

    @PostMapping("/films/{filmId}/props")
    public ResponseEntity<PropInfo> addProp(@PathVariable Long filmId, @RequestBody PropRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(executor.execute(new AddPropCommand(filmId, request)));
    }

    @GetMapping("/films/{filmId}/props")
    public List<PropInfo> getProps(@PathVariable Long filmId) {
        return executor.execute(new GetPropsCommand(filmId));
    }

    @DeleteMapping("/props/{id}")
    public ResponseEntity<Void> deleteProp(@PathVariable Long id) {
        executor.execute(new DeletePropCommand(id));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/films/{filmId}/cast")
    public ResponseEntity<CastMemberInfo> addCastMember(@PathVariable Long filmId,
                                                        @RequestBody CastMemberRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(executor.execute(new AddCastMemberCommand(filmId, request)));
    }

    @GetMapping("/films/{filmId}/cast")
    public List<CastMemberInfo> getCast(@PathVariable Long filmId) {
        return executor.execute(new GetCastCommand(filmId));
    }

    @DeleteMapping("/cast/{id}")
    public ResponseEntity<Void> deleteCastMember(@PathVariable Long id) {
        executor.execute(new DeleteCastMemberCommand(id));
        return ResponseEntity.noContent().build();
    }
}
