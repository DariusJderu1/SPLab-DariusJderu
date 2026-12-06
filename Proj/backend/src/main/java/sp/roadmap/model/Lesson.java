package sp.roadmap.model;

public class Lesson extends LearningActivity
{
    private String content;

    public Lesson(String title, String content, int estimatedDurationMinutes)
    {
        super(title, estimatedDurationMinutes);
        this.content = content;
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
