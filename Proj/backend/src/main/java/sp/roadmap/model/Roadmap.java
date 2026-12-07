package sp.roadmap.model;

import jakarta.persistence.Entity;

@Entity
public class Roadmap extends LearningModule
{
    protected Roadmap()
    {
    }

    public Roadmap(String title)
    {
        super(title);
    }

    @Override
    public void accept(Visitor visitor)
    {
        visitor.visit(this);
        acceptChildren(visitor);
    }
}
