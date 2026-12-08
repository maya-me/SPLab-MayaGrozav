package ro.uvt.info.storyboard.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ro.uvt.info.storyboard.model.Prop;

@Repository
public interface PropRepository extends JpaRepository<Prop, Long> {
}
