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
        if(node == null)
            throw new IllegalArgumentException("Nodul nu poate fi null.");

        if(node instanceof Roadmap)
            throw new IllegalArgumentException("Un plan nu poate fi copilul altui nod.");

        if(node.getParent() != null)
            throw new IllegalArgumentException("Nodul are deja un parinte.");

        // Nu putem adauga modulul in el insusi sau unul dintre stramosii lui.
        for(LearningModule ancestor = this; ancestor != null; ancestor = ancestor.getParent())
        {
            if(ancestor == node)
                throw new IllegalArgumentException("Adaugarea nodului ar crea un ciclu.");
        }

        children.add(node);
        node.setParent(this);
    }

    public void remove(LearningNode node)
    {
        if(children.remove(node))
            node.setParent(null);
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
