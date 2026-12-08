package ro.uvt.info.storyboard.errors;

import java.util.List;

public class ConflictException extends RuntimeException {

    private final List<String> usedIn;

    public ConflictException(String message, List<String> usedIn) {
        super(message);
        this.usedIn = List.copyOf(usedIn);
    }

    public List<String> getUsedIn() {
        return usedIn;
    }
}
