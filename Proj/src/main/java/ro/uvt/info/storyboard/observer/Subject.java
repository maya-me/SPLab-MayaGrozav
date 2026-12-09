package ro.uvt.info.storyboard.observer;

public interface Subject {

    void attach(Observer observer);

    void detach(Observer observer);

    void notifyObservers(String change);
}
