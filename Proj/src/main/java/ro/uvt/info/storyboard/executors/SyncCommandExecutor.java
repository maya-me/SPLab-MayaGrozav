package ro.uvt.info.storyboard.executors;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import ro.uvt.info.storyboard.commands.Command;
import ro.uvt.info.storyboard.commands.CommandContext;
import ro.uvt.info.storyboard.observer.Subject;

@Component
public class SyncCommandExecutor implements CommandExecutor {

    private final CommandContext context;
    private final Subject subject;

    public SyncCommandExecutor(CommandContext context, Subject subject) {
        this.context = context;
        this.subject = subject;
    }

    @Override
    @Transactional
    public <T> T execute(Command<T> command) {
        T result = command.execute(context);
        if (command.changesData()) {
            notifyAfterCommit(command.getClass().getSimpleName());
        }
        return result;
    }

    private void notifyAfterCommit(String change) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            subject.notifyObservers(change);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                subject.notifyObservers(change);
            }
        });
    }
}
