package sp.roadmap.persistence;

import org.springframework.stereotype.Repository;
import sp.roadmap.model.Roadmap;

import java.util.List;
import java.util.Optional;

@Repository
public class RoadmapsRepositoryAdapter implements CrudRepository<Roadmap, Integer>
{
    private final RoadmapsRepository roadmapsRepository;

    public RoadmapsRepositoryAdapter(RoadmapsRepository roadmapsRepository)
    {
        this.roadmapsRepository = roadmapsRepository;
    }

    @Override
    public Roadmap save(Roadmap roadmap)
    {
        return roadmapsRepository.save(roadmap);
    }

    @Override
    public Optional<Roadmap> findById(Integer id)
    {
        return roadmapsRepository.findById(id);
    }

    @Override
    public List<Roadmap> findAll()
    {
        return roadmapsRepository.findAll();
    }

    @Override
    public void delete(Roadmap roadmap)
    {
        roadmapsRepository.delete(roadmap);
    }
}
