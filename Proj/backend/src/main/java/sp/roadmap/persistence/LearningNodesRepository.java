package sp.roadmap.persistence;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import sp.roadmap.model.LearningNode;

import java.util.Optional;

public interface LearningNodesRepository extends JpaRepository<LearningNode, Integer>
{
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select node from LearningNode node where node.id = :id")
    Optional<LearningNode> findByIdForUpdate(@Param("id") Integer id);
}
