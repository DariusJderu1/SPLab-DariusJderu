package sp.roadmap.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Lob;

@Entity
public class Exercise extends LearningActivity
{
    @Lob
    private String instructions;

    protected Exercise()
    {
    }

    public Exercise(String title, String instructions, int estimatedDurationMinutes)
    {
        super(title, estimatedDurationMinutes);
        this.instructions = instructions;
    }

    @Override
    public void accept(Visitor visitor)
    {
        visitor.visit(this);
    }

    public String getInstructions()
    {
        return instructions;
    }

    public void setInstructions(String instructions)
    {
        this.instructions = instructions;
    }
}
