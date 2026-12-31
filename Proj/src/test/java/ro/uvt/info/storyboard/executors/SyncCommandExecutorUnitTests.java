package ro.uvt.info.storyboard.executors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import ro.uvt.info.storyboard.commands.Command;
import ro.uvt.info.storyboard.commands.CommandContext;
import ro.uvt.info.storyboard.observer.Subject;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@Tag("unit")
class SyncCommandExecutorUnitTests {

    private Subject subject;
    private SyncCommandExecutor executor;

    @BeforeEach
    void setUp() {
        subject = mock(Subject.class);
        executor = new SyncCommandExecutor(null, subject);
    }

    @AfterEach
    void endTransaction() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    private static class ChangeCommand implements Command<String> {
        @Override
        public String execute(CommandContext context) {
            return "done";
        }
    }

    private static class ReadCommand extends ChangeCommand {
        @Override
        public boolean changesData() {
            return false;
        }
    }

    private static class FailingCommand extends ChangeCommand {
        @Override
        public String execute(CommandContext context) {
            throw new IllegalStateException("failed");
        }
    }

    @Test
    void resultOfTheCommandIsReturned() {
        assertEquals("done", executor.execute(new ChangeCommand()));
    }

    @Test
    void changesAreAnnounced() {
        executor.execute(new ChangeCommand());
        verify(subject).notifyObservers("ChangeCommand");
    }

    @Test
    void readsAreNotAnnounced() {
        executor.execute(new ReadCommand());
        verify(subject, never()).notifyObservers(any());
    }

    @Test
    void failuresAreNotAnnounced() {
        assertThrows(IllegalStateException.class, () -> executor.execute(new FailingCommand()));
        verify(subject, never()).notifyObservers(any());
    }

    @Test
    void insideATransactionTheAnnouncementWaitsForTheCommit() {
        TransactionSynchronizationManager.initSynchronization();
        executor.execute(new ChangeCommand());
        verify(subject, never()).notifyObservers(any());

        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
        verify(subject).notifyObservers("ChangeCommand");
    }
}
