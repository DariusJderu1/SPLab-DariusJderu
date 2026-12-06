package sp.roadmap.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import sp.roadmap.model.Roadmap;

public interface RoadmapsRepository extends JpaRepository<Roadmap, Integer>
{
}
