package ro.uvt.info.storyboard.visitors;

import ro.uvt.info.storyboard.dto.RuntimeSummary;
import ro.uvt.info.storyboard.dto.SceneRuntime;
import ro.uvt.info.storyboard.model.Scene;
import ro.uvt.info.storyboard.model.Shot;
import ro.uvt.info.storyboard.model.StoryVisitor;

import java.util.ArrayList;
import java.util.List;

public class RuntimeVisitor implements StoryVisitor {

    private final List<SceneRuntime> scenes = new ArrayList<>();
    private Scene currentScene;
    private int currentShots;
    private int currentSec;
    private int totalSec;

    @Override
    public void visitScene(Scene scene) {
        closeCurrentScene();
        currentScene = scene;
        currentShots = 0;
        currentSec = 0;
    }

    @Override
    public void visitShot(Shot shot) {
        currentShots++;
        currentSec += shot.getDurationSec();
        totalSec += shot.getDurationSec();
    }

    public RuntimeSummary getResult() {
        closeCurrentScene();
        return new RuntimeSummary(totalSec, List.copyOf(scenes));
    }

    private void closeCurrentScene() {
        if (currentScene != null) {
            scenes.add(new SceneRuntime(currentScene.getId(), currentScene.getTitle(), currentShots, currentSec));
            currentScene = null;
        }
    }
}
