package sp.roadmap.model;

public abstract class LearningNode
{
    private String title;

    protected LearningNode(String title)
    {
        this.title = title;
    }

    public String getTitle()
    {
        return title;
    }

    public void setTitle(String title)
    {
        this.title = title;
    }
}
