package ro.uvt.info.storyboard.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ro.uvt.info.storyboard.model.ShotText;

@Repository
public interface ShotTextRepository extends JpaRepository<ShotText, Long> {
}
