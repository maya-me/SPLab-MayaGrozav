package ro.uvt.info.storyboard.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ro.uvt.info.storyboard.model.StoryElement;

@Repository
public interface StoryElementRepository extends JpaRepository<StoryElement, Long> {
}
