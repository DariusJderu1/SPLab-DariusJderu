# Learning Roadmap Builder

Aplicatie pentru planuri de invatare. Un plan contine module si submodule, cu lectii, exercitii, resurse si notite. Aplicatia permite editarea si stergerea elementelor, marcarea activitatilor ca finalizate si vizualizarea progresului.

## Pornire pe Windows

Este nevoie de Java 25 si Node.js 24. Cele doua aplicatii se pornesc in terminale separate.

1. In `Proj/backend` se ruleaza `.\mvnw.cmd spring-boot:run`. Backendul Spring Boot porneste pe portul 8080.
2. In `Proj/frontend` se ruleaza `npm.cmd ci` pentru instalarea dependentelor, apoi `npm.cmd start`.
3. Aplicatia este disponibila in browser la [localhost:4200](http://localhost:4200).

H2 salveaza datele in `Proj/backend/data/roadmap.mv.db`. Planurile raman salvate dupa repornire.

## Design patterns

- **Composite** — `LearningModule` poate contine alte module sau elemente individuale.
- **Visitor** — `LearningStatisticsVisitor` parcurge arborele si calculeaza sumarul.
- **Strategy** — `ProgressStrategy` permite calculul dupa numarul activitatilor sau dupa durata.
- **Observer** — `RoadmapSubject` notifica abonatii dupa salvare. `SseObserver` trimite evenimentul catre Angular.
- **Command** — clase precum `CreateRoadmapCommand` si `AddNodeCommand` executa operatiile din API.
- **Repository si Adapter** — `CrudRepository` defineste operatiile, iar adapterele le conecteaza la Spring Data JPA.
- **DI si IoC** — Spring creeaza componentele si le transmite dependentele prin constructor.

## Demo

1. Se creeaza un plan cu un modul, o lectie de 10 minute si un exercitiu de 90 de minute.
2. Se deschide acelasi plan intr-un al doilea tab. In primul tab, lectia se marcheaza ca finalizata.
3. In al doilea tab, sumarul se actualizeaza automat: 1 din 2 activitati finalizate si 90 de minute ramase.
4. Se compara cele doua metode de calcul din sumar. Progresul este 50% dupa numarul activitatilor si 10% dupa durata.
