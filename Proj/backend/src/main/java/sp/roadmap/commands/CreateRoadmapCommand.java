package sp.roadmap.commands;

import sp.roadmap.model.Roadmap;

public class CreateRoadmapCommand
{
    public Roadmap execute(CommandContext context, String title)
    {
        return context.roadmapsRepository().save(new Roadmap(title));
    }
}
