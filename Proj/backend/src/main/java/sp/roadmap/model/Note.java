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

    public String getText()
    {
        return text;
    }

    public void setText(String text)
    {
        this.text = text;
    }
}
