package sp.roadmap.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

@Entity
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class LearningNode
{
    @Id
    @GeneratedValue
    private Integer id;

    private String title;

    @ManyToOne
    // Legatura este scrisa in baza prin lista de copii a modulului.
    @JoinColumn(name = "parent_id", insertable = false, updatable = false)
    private LearningModule parent;

    // JPA foloseste constructorul fara argumente la incarcarea din baza.
    protected LearningNode()
    {
    }

    protected LearningNode(String title)
    {
        this.title = title;
    }

    public abstract void accept(Visitor visitor);

    public Integer getId()
    {
        return id;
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
