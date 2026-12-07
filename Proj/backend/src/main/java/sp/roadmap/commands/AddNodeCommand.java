package sp.roadmap.commands;

import sp.roadmap.model.LearningModule;
import sp.roadmap.model.LearningNode;

public class AddNodeCommand
{
    public LearningNode execute(CommandContext context, LearningModule parent, LearningNode node)
    {
        parent.add(node);
        return context.nodesRepository().save(node);
    }
}
