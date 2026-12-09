package ro.uvt.info.storyboard.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ro.uvt.info.storyboard.model.Scene;

import java.util.Optional;

@Repository
public interface SceneRepository extends JpaRepository<Scene, Long> {

    @Query("select s from Scene s join s.shots sh where sh.id = :shotId")
    Optional<Scene> findByShotId(@Param("shotId") Long shotId);
}
