package sp.roadmap.statistics;

public class ActivityCountProgressStrategy implements ProgressStrategy
{
    @Override
    public double calculatePercentage(LearningStatistics statistics)
    {
        int totalActivities = statistics.totalActivities();
        if(totalActivities == 0)
            return 0.0;

        return 100.0 * statistics.completedActivities() / totalActivities;
    }
}
