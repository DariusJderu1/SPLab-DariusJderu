package sp.roadmap.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;

@Entity
public class Resource extends LearningNode
{
    @Column(length = 2048)
    private String url;

    protected Resource()
    {
    }

    public Resource(String title, String url)
    {
        super(title);
        this.url = url;
    }

    @Override
    public void accept(Visitor visitor)
    {
        visitor.visit(this);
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
