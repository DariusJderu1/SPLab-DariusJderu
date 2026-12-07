package sp.roadmap.commands;

import sp.roadmap.model.Exercise;
import sp.roadmap.model.LearningActivity;
import sp.roadmap.model.LearningNode;
import sp.roadmap.model.Lesson;
import sp.roadmap.model.Note;
import sp.roadmap.model.Resource;

public record UpdateNodeCommand(String title, String content, String url,
                                Integer estimatedDurationMinutes, Boolean completed)
{
    public LearningNode execute(CommandContext context, LearningNode node)
    {
        if(title != null)
            node.setTitle(title);

        if(content != null)
        {
            switch(node)
            {
                case Lesson lesson -> lesson.setContent(content);
                case Exercise exercise -> exercise.setInstructions(content);
                case Note note -> note.setText(content);
                default -> throw new IllegalArgumentException("Nodul nu are continut text.");
            }
        }

        if(url != null && node instanceof Resource resource)
            resource.setUrl(url);

        if(node instanceof LearningActivity activity)
        {
            if(estimatedDurationMinutes != null)
                activity.setEstimatedDurationMinutes(estimatedDurationMinutes);
            if(completed != null)
                activity.setCompleted(completed);
        }

        return context.nodesRepository().save(node);
    }
}
