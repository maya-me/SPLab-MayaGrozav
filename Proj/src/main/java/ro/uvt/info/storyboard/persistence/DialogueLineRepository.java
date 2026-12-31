package ro.uvt.info.storyboard.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ro.uvt.info.storyboard.model.DialogueLine;

import java.util.List;

@Repository
public interface DialogueLineRepository extends JpaRepository<DialogueLine, Long> {

    @Query("select d from DialogueLine d where d.castMember.id = :castMemberId order by d.id")
    List<DialogueLine> findByCastMemberId(@Param("castMemberId") Long castMemberId);
}
