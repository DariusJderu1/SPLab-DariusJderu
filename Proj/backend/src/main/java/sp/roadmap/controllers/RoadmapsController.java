package sp.roadmap.controllers;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import sp.roadmap.commands.AddNodeCommand;
import sp.roadmap.commands.CommandContext;
import sp.roadmap.commands.CreateRoadmapCommand;
import sp.roadmap.commands.DeleteNodeCommand;
import sp.roadmap.commands.DeleteRoadmapCommand;
import sp.roadmap.commands.GetAllRoadmapsCommand;
import sp.roadmap.commands.GetRoadmapByIdCommand;
import sp.roadmap.commands.UpdateNodeCommand;
import sp.roadmap.model.Exercise;
import sp.roadmap.model.LearningActivity;
import sp.roadmap.model.LearningModule;
import sp.roadmap.model.LearningNode;
import sp.roadmap.model.Lesson;
import sp.roadmap.model.Note;
import sp.roadmap.model.Resource;
import sp.roadmap.model.Roadmap;
import sp.roadmap.observers.RoadmapChangedEvent;
import sp.roadmap.persistence.CrudRepository;
import sp.roadmap.persistence.NodeRepository;
import sp.roadmap.statistics.ActivityCountProgressStrategy;
import sp.roadmap.statistics.EstimatedDurationProgressStrategy;
import sp.roadmap.statistics.LearningStatistics;
import sp.roadmap.statistics.LearningStatisticsVisitor;
import sp.roadmap.statistics.ProgressStrategy;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/roadmaps")
public class RoadmapsController
{
    private final CommandContext commandContext;
    private final ApplicationEventPublisher eventPublisher;

    public RoadmapsController(CrudRepository<Roadmap, Integer> roadmapsRepository, NodeRepository nodesRepository,
                              ApplicationEventPublisher eventPublisher)
    {
        commandContext = new CommandContext(roadmapsRepository, nodesRepository);
        this.eventPublisher = eventPublisher;
    }

    @PostMapping
    @Transactional
    public ResponseEntity<CreateRoadmapResponse> createRoadmap(@RequestBody CreateRoadmapRequest request)
    {
        String title = requireTitle(request.title(), "Titlul planului este obligatoriu.");
        Roadmap roadmap = new CreateRoadmapCommand().execute(commandContext, title);
        URI location = URI.create("/api/roadmaps/" + roadmap.getId());

        eventPublisher.publishEvent(new RoadmapChangedEvent(roadmap.getId()));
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
        Roadmap roadmap = findRoadmap(id);

        // Citim copiii in tranzactie si trimitem un DTO fara legaturi inapoi spre parinti.
        return NodeResponse.from(roadmap);
    }

    @GetMapping("/{id}/summary")
    @Transactional(readOnly = true)
    public SummaryResponse getRoadmapSummary(@PathVariable("id") Integer id,
            @RequestParam(name = "strategy", defaultValue = "activities") String strategy)
    {
        return buildSummary(findRoadmap(id), strategy);
    }

    @GetMapping("/{id}/nodes/{nodeId}/summary")
    @Transactional(readOnly = true)
    public SummaryResponse getModuleSummary(@PathVariable("id") Integer id, @PathVariable("nodeId") Integer nodeId,
            @RequestParam(name = "strategy", defaultValue = "activities") String strategy)
    {
        LearningNode node = findElementInRoadmap(findRoadmap(id), nodeId);
        if(!(node instanceof LearningModule module))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sumarul este disponibil pentru planuri si module.");

        return buildSummary(module, strategy);
    }

    @PostMapping("/{id}/nodes")
    @Transactional
    public ResponseEntity<NodeResponse> addNode(@PathVariable("id") Integer id, @RequestBody AddNodeRequest request)
    {
        LearningNode node = createNode(request);
        Roadmap roadmap = findRoadmapForUpdate(id);
        LearningModule parent = findParent(roadmap, request.parentId());
        LearningNode savedNode = new AddNodeCommand().execute(commandContext, parent, node);
        eventPublisher.publishEvent(new RoadmapChangedEvent(roadmap.getId()));
        return ResponseEntity.status(HttpStatus.CREATED).body(NodeResponse.from(savedNode));
    }

    @PatchMapping("/{id}/nodes/{nodeId}")
    @Transactional
    public NodeResponse updateNode(@PathVariable("id") Integer id, @PathVariable("nodeId") Integer nodeId,
                                   @RequestBody UpdateNodeRequest request)
    {
        Roadmap roadmap = findRoadmapForUpdate(id);
        LearningNode node = findElementInRoadmap(roadmap, nodeId);
        UpdateNodeCommand command = validateNodeUpdate(node, request);
        LearningNode updatedNode = command.execute(commandContext, node);
        eventPublisher.publishEvent(new RoadmapChangedEvent(roadmap.getId()));
        return NodeResponse.from(updatedNode);
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> deleteRoadmap(@PathVariable("id") Integer id)
    {
        Roadmap roadmap = findRoadmapForUpdate(id);
        new DeleteRoadmapCommand().execute(commandContext, roadmap);
        eventPublisher.publishEvent(new RoadmapChangedEvent(roadmap.getId()));
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}/nodes/{nodeId}")
    @Transactional
    public ResponseEntity<Void> deleteNode(@PathVariable("id") Integer id, @PathVariable("nodeId") Integer nodeId)
    {
        Roadmap roadmap = findRoadmapForUpdate(id);
        LearningNode node = findElementInRoadmap(roadmap, nodeId);
        new DeleteNodeCommand().execute(commandContext, node);
        eventPublisher.publishEvent(new RoadmapChangedEvent(roadmap.getId()));
        return ResponseEntity.noContent().build();
    }

    private SummaryResponse buildSummary(LearningModule root, String strategy)
    {
        ProgressStrategy progressStrategy = switch(strategy)
        {
            case "activities" -> new ActivityCountProgressStrategy();
            case "duration" -> new EstimatedDurationProgressStrategy();
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Strategia trebuie sa fie activities sau duration.");
        };

        LearningStatistics statistics = LearningStatisticsVisitor.calculate(root);
        double progressPercentage = progressStrategy.calculatePercentage(statistics);
        return new SummaryResponse(statistics.totalActivities(), statistics.completedActivities(),
                statistics.totalEstimatedMinutes(), statistics.remainingEstimatedMinutes(), strategy, progressPercentage);
    }

    private Roadmap findRoadmap(Integer id)
    {
        return new GetRoadmapByIdCommand().execute(commandContext, id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Planul nu exista."));
    }

    private LearningNode findElementInRoadmap(Roadmap roadmap, Integer nodeId)
    {
        String missingNodeMessage = "Elementul nu exista in acest plan.";
        if(roadmap.getId().equals(nodeId))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, missingNodeMessage);

        return findNodeInRoadmap(roadmap, nodeId, missingNodeMessage);
    }

    private Roadmap findRoadmapForUpdate(Integer id)
    {
        // Modificarile simultane din acelasi plan se executa pe rand.
        return commandContext.nodesRepository().findByIdForUpdate(id)
                .filter(Roadmap.class::isInstance)
                .map(Roadmap.class::cast)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Planul nu exista."));
    }

    private LearningModule findParent(Roadmap roadmap, Integer parentId)
    {
        if(parentId == null || parentId.equals(roadmap.getId()))
            return roadmap;

        LearningNode parent = findNodeInRoadmap(roadmap, parentId, "Parintele nu exista in acest plan.");
        if(!(parent instanceof LearningModule module))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Doar planurile si modulele pot contine elemente.");

        return module;
    }

    private LearningNode findNodeInRoadmap(Roadmap roadmap, Integer nodeId, String missingNodeMessage)
    {
        LearningNode node = commandContext.nodesRepository().findById(nodeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, missingNodeMessage));

        LearningNode root = node;
        while(root.getParent() != null)
            root = root.getParent();

        if(!roadmap.getId().equals(root.getId()))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, missingNodeMessage);

        return node;
    }

    private UpdateNodeCommand validateNodeUpdate(LearningNode node, UpdateNodeRequest request)
    {
        if(request.title() == null && request.content() == null && request.url() == null
                && request.estimatedDurationMinutes() == null && request.completed() == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trimite cel putin un camp de modificat.");

        if(request.content() != null && !(node instanceof LearningActivity || node instanceof Note))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Elementul nu are continut text.");

        if(request.url() != null && !(node instanceof Resource))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Doar resursele pot avea un link.");

        if((request.estimatedDurationMinutes() != null || request.completed() != null)
                && !(node instanceof LearningActivity))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Doar lectiile si exercitiile au durata si stare.");

        String title = request.title() == null ? null : requireTitle(request.title(), "Titlul elementului este obligatoriu.");
        String content = request.content() == null ? null : requireContent(request.content());
        String url = request.url() == null ? null : requireUrl(request.url());
        Integer duration = request.estimatedDurationMinutes() == null ? null : requireDuration(request.estimatedDurationMinutes());

        return new UpdateNodeCommand(title, content, url, duration, request.completed());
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

    public record SummaryResponse(int totalActivities, int completedActivities, long totalEstimatedMinutes,
                                  long remainingEstimatedMinutes, String strategy, double progressPercentage)
    {
    }

    public record AddNodeRequest(Integer parentId, String type, String title, String content, String url,
                                 Integer estimatedDurationMinutes)
    {
    }

    public record UpdateNodeRequest(String title, String content, String url,
                                    Integer estimatedDurationMinutes, Boolean completed)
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
