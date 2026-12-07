package sp.roadmap.controllers;

import com.fasterxml.jackson.annotation.JsonInclude;
import sp.roadmap.model.Exercise;
import sp.roadmap.model.LearningActivity;
import sp.roadmap.model.LearningModule;
import sp.roadmap.model.LearningNode;
import sp.roadmap.model.Lesson;
import sp.roadmap.model.Note;
import sp.roadmap.model.Resource;
import sp.roadmap.model.Roadmap;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record NodeResponse(Integer id, String title, String type, String content, String url,
                           Integer estimatedDurationMinutes, Boolean completed, List<NodeResponse> children)
{
    public static NodeResponse from(LearningNode node)
    {
        if(node instanceof LearningModule module)
        {
            List<NodeResponse> children = module.getChildren().stream()
                    .map(NodeResponse::from)
                    .toList();

            String type = node instanceof Roadmap ? "ROADMAP" : "MODULE";
            return new NodeResponse(node.getId(), node.getTitle(), type, null, null, null, null, children);
        }

        String type;
        String content = null;
        String url = null;

        if(node instanceof Lesson lesson)
        {
            type = "LESSON";
            content = lesson.getContent();
        }
        else if(node instanceof Exercise exercise)
        {
            type = "EXERCISE";
            content = exercise.getInstructions();
        }
        else if(node instanceof Resource resource)
        {
            type = "RESOURCE";
            url = resource.getUrl();
        }
        else if(node instanceof Note note)
        {
            type = "NOTE";
            content = note.getText();
        }
        else
            throw new IllegalArgumentException("Tip de nod necunoscut.");

        Integer duration = null;
        Boolean completed = null;
        if(node instanceof LearningActivity activity)
        {
            duration = activity.getEstimatedDurationMinutes();
            completed = activity.isCompleted();
        }

        return new NodeResponse(node.getId(), node.getTitle(), type, content, url, duration, completed, List.of());
    }
}
