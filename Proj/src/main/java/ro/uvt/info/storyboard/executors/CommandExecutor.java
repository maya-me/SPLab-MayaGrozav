package ro.uvt.info.storyboard.executors;

import ro.uvt.info.storyboard.commands.Command;

public interface CommandExecutor {

    <T> T execute(Command<T> command);
}
