package sp.roadmap.persistence;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import sp.roadmap.model.LearningModule;
import sp.roadmap.model.LearningNode;

import java.util.List;
import java.util.Optional;

@Repository
public class LearningNodesRepositoryAdapter implements NodeRepository
{
    private final LearningNodesRepository learningNodesRepository;

    public LearningNodesRepositoryAdapter(LearningNodesRepository learningNodesRepository)
    {
        this.learningNodesRepository = learningNodesRepository;
    }

    @Override
    public LearningNode save(LearningNode node)
    {
        return learningNodesRepository.save(node);
    }

    @Override
    public Optional<LearningNode> findById(Integer id)
    {
        return learningNodesRepository.findById(id);
    }

    @Override
    public Optional<LearningNode> findByIdForUpdate(Integer id)
    {
        return learningNodesRepository.findByIdForUpdate(id);
    }

    @Override
    public List<LearningNode> findAll()
    {
        return learningNodesRepository.findAll();
    }

    @Override
    @Transactional
    public void delete(LearningNode node)
    {
        if(node.getId() == null)
            return;

        // Folosim nodul gestionat de JPA pentru a actualiza si lista parintelui.
        learningNodesRepository.findById(node.getId()).ifPresent(existingNode ->
        {
            LearningModule parent = existingNode.getParent();
            if(parent != null)
                parent.remove(existingNode);

            learningNodesRepository.delete(existingNode);
        });
    }
}
