package sp.roadmap.statistics;

public class EstimatedDurationProgressStrategy implements ProgressStrategy
{
    @Override
    public double calculatePercentage(LearningStatistics statistics)
    {
        long totalMinutes = statistics.totalEstimatedMinutes();
        if(totalMinutes == 0)
            return 0.0;

        long completedMinutes = totalMinutes - statistics.remainingEstimatedMinutes();
        return 100.0 * completedMinutes / totalMinutes;
    }
}
