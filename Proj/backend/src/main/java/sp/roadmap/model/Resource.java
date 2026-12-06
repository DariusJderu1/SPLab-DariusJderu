package sp.roadmap.model;

public class Resource extends LearningNode
{
    private String url;

    public Resource(String title, String url)
    {
        super(title);
        this.url = url;
    }

    public String getUrl()
    {
        return url;
    }

    public void setUrl(String url)
    {
        this.url = url;
    }
}
