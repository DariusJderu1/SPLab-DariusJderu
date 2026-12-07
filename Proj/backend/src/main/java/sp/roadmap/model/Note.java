package sp.roadmap.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Lob;

@Entity
public class Note extends LearningNode
{
    @Lob
    private String text;

    protected Note()
    {
    }

    public Note(String title, String text)
    {
        super(title);
        this.text = text;
    }

    @Override
    public void accept(Visitor visitor)
    {
        visitor.visit(this);
    }

    public String getText()
    {
        return text;
    }

    public void setText(String text)
    {
        this.text = text;
    }
}
