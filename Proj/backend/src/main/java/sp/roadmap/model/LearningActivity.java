package sp.roadmap.model;

import jakarta.persistence.Entity;

@Entity
public abstract class LearningActivity extends LearningNode
{
    private int estimatedDurationMinutes;
    private boolean completed;

    protected LearningActivity()
    {
    }

    protected LearningActivity(String title, int estimatedDurationMinutes)
    {
        super(title);
        setEstimatedDurationMinutes(estimatedDurationMinutes);
    }

    public int getEstimatedDurationMinutes()
    {
        return estimatedDurationMinutes;
    }

    public void setEstimatedDurationMinutes(int estimatedDurationMinutes)
    {
        if(estimatedDurationMinutes <= 0)
            throw new IllegalArgumentException("Durata estimata trebuie sa fie pozitiva.");

        this.estimatedDurationMinutes = estimatedDurationMinutes;
    }

    public boolean isCompleted()
    {
        return completed;
    }

    public void setCompleted(boolean completed)
    {
        this.completed = completed;
    }
}
