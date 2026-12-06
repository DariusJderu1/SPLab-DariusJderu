package sp.roadmap.model;

public abstract class LearningNode
{
    private String title;
    private LearningModule parent;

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

    public LearningModule getParent()
    {
        return parent;
    }

    // Parintele este actualizat de modul la adaugarea sau eliminarea nodului.
    void setParent(LearningModule parent)
    {
        this.parent = parent;
    }
}
