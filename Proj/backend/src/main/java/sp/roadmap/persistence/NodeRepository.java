package sp.roadmap.persistence;

import sp.roadmap.model.LearningNode;

import java.util.Optional;

public interface NodeRepository extends CrudRepository<LearningNode, Integer>
{
    Optional<LearningNode> findByIdForUpdate(Integer id);
}
