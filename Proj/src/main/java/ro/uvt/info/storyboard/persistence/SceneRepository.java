package ro.uvt.info.storyboard.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ro.uvt.info.storyboard.model.Scene;

@Repository
public interface SceneRepository extends JpaRepository<Scene, Long> {
}
