package sp.roadmap.commands;

import sp.roadmap.model.Roadmap;
import sp.roadmap.persistence.CrudRepository;
import sp.roadmap.persistence.NodeRepository;

public record CommandContext(CrudRepository<Roadmap, Integer> roadmapsRepository, NodeRepository nodesRepository)
{
}
