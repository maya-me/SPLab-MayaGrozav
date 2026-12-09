package ro.uvt.info.storyboard.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ro.uvt.info.storyboard.model.Shot;

import java.util.Optional;

@Repository
public interface ShotRepository extends JpaRepository<Shot, Long> {

    @Query("select s from Shot s join s.texts t where t.id = :textId")
    Optional<Shot> findByTextId(@Param("textId") Long textId);
}
