package sp.roadmap.commands;

import sp.roadmap.model.Roadmap;
import sp.roadmap.persistence.CrudRepository;

public record CommandContext(CrudRepository<Roadmap, Integer> roadmapsRepository)
{
}
