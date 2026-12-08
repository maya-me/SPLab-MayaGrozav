package ro.uvt.info.storyboard.executors;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ro.uvt.info.storyboard.commands.Command;
import ro.uvt.info.storyboard.commands.CommandContext;

@Component
public class SyncCommandExecutor implements CommandExecutor {

    private final CommandContext context;

    public SyncCommandExecutor(CommandContext context) {
        this.context = context;
    }

    @Override
    @Transactional
    public <T> T execute(Command<T> command) {
        return command.execute(context);
    }
}
