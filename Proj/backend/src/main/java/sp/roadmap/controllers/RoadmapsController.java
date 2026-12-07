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
import sp.roadmap.commands.AddNodeCommand;
import sp.roadmap.commands.CommandContext;
import sp.roadmap.commands.CreateRoadmapCommand;
import sp.roadmap.commands.GetAllRoadmapsCommand;
import sp.roadmap.commands.GetRoadmapByIdCommand;
import sp.roadmap.model.Exercise;
import sp.roadmap.model.LearningModule;
import sp.roadmap.model.LearningNode;
import sp.roadmap.model.Lesson;
import sp.roadmap.model.Note;
import sp.roadmap.model.Resource;
import sp.roadmap.model.Roadmap;
import sp.roadmap.persistence.CrudRepository;
import sp.roadmap.persistence.NodeRepository;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/roadmaps")
public class RoadmapsController
{
    private final CommandContext commandContext;

    public RoadmapsController(CrudRepository<Roadmap, Integer> roadmapsRepository, NodeRepository nodesRepository)
    {
        commandContext = new CommandContext(roadmapsRepository, nodesRepository);
    }

    @PostMapping
    public ResponseEntity<CreateRoadmapResponse> createRoadmap(@RequestBody CreateRoadmapRequest request)
    {
        String title = requireTitle(request.title(), "Titlul planului este obligatoriu.");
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

    @PostMapping("/{id}/nodes")
    @Transactional
    public ResponseEntity<NodeResponse> addNode(@PathVariable("id") Integer id, @RequestBody AddNodeRequest request)
    {
        LearningNode node = createNode(request);

        // Adaugarile simultane in acelasi plan asteapta ca ordinea copiilor sa fie salvata.
        Roadmap roadmap = commandContext.nodesRepository().findByIdForUpdate(id)
                .filter(Roadmap.class::isInstance)
                .map(Roadmap.class::cast)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Planul nu exista."));

        LearningModule parent = findParent(roadmap, request.parentId());
        LearningNode savedNode = new AddNodeCommand().execute(commandContext, parent, node);
        return ResponseEntity.status(HttpStatus.CREATED).body(NodeResponse.from(savedNode));
    }

    private LearningModule findParent(Roadmap roadmap, Integer parentId)
    {
        if(parentId == null || parentId.equals(roadmap.getId()))
            return roadmap;

        LearningNode parent = commandContext.nodesRepository().findById(parentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Parintele nu exista in acest plan."));

        LearningNode root = parent;
        while(root.getParent() != null)
            root = root.getParent();

        if(!roadmap.getId().equals(root.getId()))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Parintele nu exista in acest plan.");

        if(!(parent instanceof LearningModule module))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Doar planurile si modulele pot contine elemente.");

        return module;
    }

    private LearningNode createNode(AddNodeRequest request)
    {
        String title = requireTitle(request.title(), "Titlul elementului este obligatoriu.");
        if(request.type() == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tipul elementului este obligatoriu.");

        return switch(request.type())
        {
            case "MODULE" -> new LearningModule(title);
            case "LESSON" -> new Lesson(title, requireContent(request.content()),
                    requireDuration(request.estimatedDurationMinutes()));
            case "EXERCISE" -> new Exercise(title, requireContent(request.content()),
                    requireDuration(request.estimatedDurationMinutes()));
            case "RESOURCE" -> new Resource(title, requireUrl(request.url()));
            case "NOTE" -> new Note(title, requireContent(request.content()));
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tip de element necunoscut.");
        };
    }

    private String requireTitle(String title, String missingTitleMessage)
    {
        if(title == null || title.isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, missingTitleMessage);

        String trimmedTitle = title.strip();
        if(trimmedTitle.length() > 255)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Titlul poate avea cel mult 255 de caractere.");

        return trimmedTitle;
    }

    private String requireContent(String content)
    {
        if(content == null || content.isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Continutul elementului este obligatoriu.");

        return content;
    }

    private int requireDuration(Integer duration)
    {
        if(duration == null || duration <= 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Durata estimata trebuie sa fie pozitiva.");

        return duration;
    }

    private String requireUrl(String url)
    {
        if(url == null || url.isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Linkul resursei este obligatoriu.");

        String trimmedUrl = url.strip();
        if(trimmedUrl.length() > 2048)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Linkul poate avea cel mult 2048 de caractere.");

        URI uri;
        try
        {
            uri = URI.create(trimmedUrl);
        }
        catch(IllegalArgumentException exception)
        {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Linkul resursei este invalid.");
        }

        if(uri.getHost() == null || !("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme())))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Linkul trebuie sa foloseasca HTTP sau HTTPS.");

        return trimmedUrl;
    }

    public record AddNodeRequest(Integer parentId, String type, String title, String content, String url,
                                 Integer estimatedDurationMinutes)
    {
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
