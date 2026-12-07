package sp.roadmap.commands;

import sp.roadmap.model.Roadmap;

import java.util.Optional;

public class GetRoadmapByIdCommand
{
    public Optional<Roadmap> execute(CommandContext context, Integer id)
    {
        return context.roadmapsRepository().findById(id);
    }
}
