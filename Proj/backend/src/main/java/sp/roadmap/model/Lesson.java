package sp.roadmap.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Lob;

@Entity
public class Lesson extends LearningActivity
{
    @Lob
    private String content;

    protected Lesson()
    {
    }

    public Lesson(String title, String content, int estimatedDurationMinutes)
    {
        super(title, estimatedDurationMinutes);
        this.content = content;
    }

    @Override
    public void accept(Visitor visitor)
    {
        visitor.visit(this);
    }

    public String getContent()
    {
        return content;
    }

    public void setContent(String content)
    {
        this.content = content;
    }
}
