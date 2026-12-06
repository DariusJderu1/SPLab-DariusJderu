package sp.roadmap.model;

public class Exercise extends LearningActivity
{
    private String instructions;

    public Exercise(String title, String instructions, int estimatedDurationMinutes)
    {
        super(title, estimatedDurationMinutes);
        this.instructions = instructions;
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
