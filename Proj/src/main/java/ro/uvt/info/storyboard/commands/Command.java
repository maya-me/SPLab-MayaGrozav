package ro.uvt.info.storyboard.commands;

public interface Command<T> {

    T execute(CommandContext context);

    default boolean changesData() {
        return true;
    }
}
