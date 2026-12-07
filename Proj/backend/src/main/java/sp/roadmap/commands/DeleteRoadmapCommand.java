package sp.roadmap.commands;

import sp.roadmap.model.Roadmap;

public class DeleteRoadmapCommand
{
    public void execute(CommandContext context, Roadmap roadmap)
    {
        context.roadmapsRepository().delete(roadmap);
    }
}
