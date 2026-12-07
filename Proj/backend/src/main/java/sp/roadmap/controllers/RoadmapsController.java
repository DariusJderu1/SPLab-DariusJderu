package sp.roadmap.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import sp.roadmap.commands.CommandContext;
import sp.roadmap.commands.CreateRoadmapCommand;
import sp.roadmap.commands.GetAllRoadmapsCommand;
import sp.roadmap.commands.GetRoadmapByIdCommand;
import sp.roadmap.model.Roadmap;
import sp.roadmap.persistence.CrudRepository;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/roadmaps")
public class RoadmapsController
{
    private final CommandContext commandContext;

    public RoadmapsController(CrudRepository<Roadmap, Integer> roadmapsRepository)
    {
        commandContext = new CommandContext(roadmapsRepository);
    }

    @PostMapping
    public ResponseEntity<CreateRoadmapResponse> createRoadmap(@RequestBody CreateRoadmapRequest request)
    {
        if(request.title() == null || request.title().isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Titlul planului este obligatoriu.");

        String title = request.title().strip();
        if(title.length() > 255)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Titlul poate avea cel mult 255 de caractere.");

        Roadmap roadmap = new CreateRoadmapCommand().execute(commandContext, title);
        URI location = URI.create("/api/roadmaps/" + roadmap.getId());

        return ResponseEntity.created(location)
                .body(new CreateRoadmapResponse(roadmap.getId(), roadmap.getTitle()));
    }

    @GetMapping
    public List<RoadmapListResponse> getAllRoadmaps()
    {
        return new GetAllRoadmapsCommand().execute(commandContext).stream()
                .map(roadmap -> new RoadmapListResponse(roadmap.getId(), roadmap.getTitle()))
                .toList();
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public NodeResponse getRoadmapById(@PathVariable("id") Integer id)
    {
        Roadmap roadmap = new GetRoadmapByIdCommand().execute(commandContext, id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Planul nu exista."));

        // Citim copiii in tranzactie si trimitem un DTO fara legaturi inapoi spre parinti.
        return NodeResponse.from(roadmap);
    }

    public record RoadmapListResponse(Integer id, String title)
    {
    }

    public record CreateRoadmapRequest(String title)
    {
    }

    public record CreateRoadmapResponse(Integer id, String title)
    {
    }
}
