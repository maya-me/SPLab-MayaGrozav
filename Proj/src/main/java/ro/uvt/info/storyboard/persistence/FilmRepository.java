package ro.uvt.info.storyboard.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ro.uvt.info.storyboard.model.Film;

import java.util.Optional;

@Repository
public interface FilmRepository extends JpaRepository<Film, Long> {

    @Query("select f from Film f join f.scenes s where s.id = :sceneId")
    Optional<Film> findBySceneId(@Param("sceneId") Long sceneId);

    @Query("select f from Film f join f.props p where p.id = :propId")
    Optional<Film> findByPropId(@Param("propId") Long propId);

    @Query("select f from Film f join f.castMembers c where c.id = :castMemberId")
    Optional<Film> findByCastMemberId(@Param("castMemberId") Long castMemberId);
}
