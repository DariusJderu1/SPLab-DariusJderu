package sp.roadmap.model;

public class Note extends LearningNode
{
    private String text;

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
