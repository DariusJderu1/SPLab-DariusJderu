package sp.roadmap.statistics;

import sp.roadmap.model.Exercise;
import sp.roadmap.model.LearningActivity;
import sp.roadmap.model.LearningModule;
import sp.roadmap.model.Lesson;
import sp.roadmap.model.Note;
import sp.roadmap.model.Resource;
import sp.roadmap.model.Roadmap;
import sp.roadmap.model.Visitor;

public class LearningStatisticsVisitor implements Visitor
{
    private int totalActivities;
    private int completedActivities;
    private long totalEstimatedMinutes;
    private long remainingEstimatedMinutes;

    private LearningStatisticsVisitor()
    {
    }

    public static LearningStatistics calculate(LearningModule root)
    {
        LearningStatisticsVisitor visitor = new LearningStatisticsVisitor();
        root.accept(visitor);
        return new LearningStatistics(visitor.totalActivities, visitor.completedActivities,
                visitor.totalEstimatedMinutes, visitor.remainingEstimatedMinutes);
    }

    @Override
    public void visit(Roadmap roadmap)
    {
    }

    @Override
    public void visit(LearningModule module)
    {
    }

    @Override
    public void visit(Lesson lesson)
    {
        countActivity(lesson);
    }

    @Override
    public void visit(Exercise exercise)
    {
        countActivity(exercise);
    }

    @Override
    public void visit(Resource resource)
    {
    }

    @Override
    public void visit(Note note)
    {
    }

    private void countActivity(LearningActivity activity)
    {
        int duration = activity.getEstimatedDurationMinutes();
        totalActivities++;
        totalEstimatedMinutes += duration;

        if(activity.isCompleted())
            completedActivities++;
        else
            remainingEstimatedMinutes += duration;
    }
}
