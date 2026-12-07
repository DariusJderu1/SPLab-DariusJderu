package sp.roadmap.commands;

import sp.roadmap.model.LearningNode;

public class DeleteNodeCommand
{
    public void execute(CommandContext context, LearningNode node)
    {
        context.nodesRepository().delete(node);
    }
}
