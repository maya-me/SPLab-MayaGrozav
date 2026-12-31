package ro.uvt.info.storyboard.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ro.uvt.info.storyboard.model.Marker;
import ro.uvt.info.storyboard.model.Shot;

import java.util.List;
import java.util.Optional;

@Repository
public interface MarkerRepository extends JpaRepository<Marker, Long> {

    @Query("select s from Shot s join s.markers m where m.id = :markerId")
    Optional<Shot> findShotByMarkerId(@Param("markerId") Long markerId);

    @Query("select m from Marker m where m.prop.id = :propId order by m.id")
    List<Marker> findByPropId(@Param("propId") Long propId);

    @Query("select m from Marker m where m.castMember.id = :castMemberId order by m.id")
    List<Marker> findByCastMemberId(@Param("castMemberId") Long castMemberId);
}
