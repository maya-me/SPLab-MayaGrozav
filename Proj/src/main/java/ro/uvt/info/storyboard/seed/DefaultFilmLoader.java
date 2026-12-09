package ro.uvt.info.storyboard.seed;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;
import ro.uvt.info.storyboard.commands.ImportFilmCommand;
import ro.uvt.info.storyboard.dto.FilmExport;
import ro.uvt.info.storyboard.executors.CommandExecutor;
import ro.uvt.info.storyboard.persistence.FilmRepository;
import tools.jackson.databind.ObjectMapper;

import java.io.InputStream;

@Component
public class DefaultFilmLoader implements ApplicationRunner {

    private final FilmRepository films;
    private final CommandExecutor executor;
    private final ObjectMapper mapper;
    private final ResourceLoader resourceLoader;
    private final boolean enabled;
    private final String location;

    public DefaultFilmLoader(FilmRepository films, CommandExecutor executor, ObjectMapper mapper,
                             ResourceLoader resourceLoader,
                             @Value("${storyboard.seed.enabled:true}") boolean enabled,
                             @Value("${storyboard.seed.file:classpath:seed/default-film.json}") String location) {
        this.films = films;
        this.executor = executor;
        this.mapper = mapper;
        this.resourceLoader = resourceLoader;
        this.enabled = enabled;
        this.location = location;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (!enabled || films.count() > 0) {
            return;
        }
        Resource resource = resourceLoader.getResource(location);
        if (!resource.exists()) {
            return;
        }
        try (InputStream input = resource.getInputStream()) {
            executor.execute(new ImportFilmCommand(mapper.readValue(input, FilmExport.class)));
        }
    }
}
