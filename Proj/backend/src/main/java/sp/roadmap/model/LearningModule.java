package sp.roadmap.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;

import java.util.ArrayList;
import java.util.List;

@Entity
public class LearningModule extends LearningNode
{
    // Salvarea si stergerea unui modul se propaga catre copiii lui.
    // Fara orphanRemoval, un nod desprins poate fi mutat in alt modul.
    @OneToMany(cascade = CascadeType.ALL)
    @JoinColumn(name = "parent_id")
    @OrderColumn(name = "child_position")
    private List<LearningNode> children = new ArrayList<>();

    protected LearningModule()
    {
    }

    public LearningModule(String title)
    {
        super(title);
    }

    @Override
    public void accept(Visitor visitor)
    {
        visitor.visit(this);
        acceptChildren(visitor);
    }

    protected void acceptChildren(Visitor visitor)
    {
        for(LearningNode child : children)
            child.accept(visitor);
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
            if(ancestor == node || (node.getId() != null && node.getId().equals(ancestor.getId())))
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
