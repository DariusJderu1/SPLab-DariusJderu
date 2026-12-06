package sp.roadmap.model;

import java.util.ArrayList;
import java.util.List;

public class LearningModule extends LearningNode
{
    private List<LearningNode> children;

    public LearningModule(String title)
    {
        super(title);
        children = new ArrayList<>();
    }

    public void add(LearningNode node)
    {
        children.add(node);
    }

    public void remove(LearningNode node)
    {
        children.remove(node);
    }

    public LearningNode get(int index)
    {
        return children.get(index);
    }

    public List<LearningNode> getChildren()
    {
        // Modificarile structurii se fac prin add si remove.
        return List.copyOf(children);
    }
}
