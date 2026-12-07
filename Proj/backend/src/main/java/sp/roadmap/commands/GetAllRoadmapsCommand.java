package sp.roadmap.commands;

import sp.roadmap.model.Roadmap;

import java.util.List;

public class GetAllRoadmapsCommand
{
    public List<Roadmap> execute(CommandContext context)
    {
        return context.roadmapsRepository().findAll();
    }
}
