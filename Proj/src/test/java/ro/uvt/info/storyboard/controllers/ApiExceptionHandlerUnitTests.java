package ro.uvt.info.storyboard.controllers;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import ro.uvt.info.storyboard.errors.BadRequestException;
import ro.uvt.info.storyboard.errors.ConflictException;
import ro.uvt.info.storyboard.errors.NotFoundException;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("unit")
class ApiExceptionHandlerUnitTests {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void notFoundBecomes404() {
        ResponseEntity<Map<String, String>> response = handler.notFound(new NotFoundException("Film 1 not found"));
        assertEquals(404, response.getStatusCode().value());
        assertEquals(Map.of("error", "Film 1 not found"), response.getBody());
    }

    @Test
    void badRequestBecomes400() {
        ResponseEntity<Map<String, String>> response = handler.badRequest(new BadRequestException("title is empty"));
        assertEquals(400, response.getStatusCode().value());
        assertEquals(Map.of("error", "title is empty"), response.getBody());
    }

    @Test
    void conflictBecomes409WithTheUsages() {
        ResponseEntity<Map<String, Object>> response =
                handler.conflict(new ConflictException("Prop 1 is still used", List.of("Scene 'A'")));
        assertEquals(409, response.getStatusCode().value());
        assertEquals(Map.of("error", "Prop 1 is still used", "usedIn", List.of("Scene 'A'")), response.getBody());
    }
}
