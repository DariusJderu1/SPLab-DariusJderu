package sp.roadmap.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import sp.roadmap.model.LearningNode;

public interface LearningNodesRepository extends JpaRepository<LearningNode, Integer>
{
}
