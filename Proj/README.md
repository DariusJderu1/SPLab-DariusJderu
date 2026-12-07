# Learning Roadmap Builder

Aplicatie pentru planuri de invatare. Un plan contine module si submodule, cu lectii, exercitii, resurse si notite. Poti edita sau sterge elementele, marca activitatile ca finalizate si vedea progresul.

## Pornire pe Windows

Ai nevoie de Java 25 si Node.js 24. Porneste cele doua aplicatii in terminale separate.

1. In `Proj/backend`, ruleaza `.\mvnw.cmd spring-boot:run`. Backendul Spring Boot porneste pe portul 8080.
2. In `Proj/frontend`, ruleaza `npm.cmd ci` pentru instalarea dependentelor, apoi `npm.cmd start`.
3. Deschide [aplicatia](http://localhost:4200).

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

1. Creeaza un plan si adauga un modul cu o lectie de 10 minute si un exercitiu de 90 de minute.
2. Deschide acelasi plan intr-un al doilea tab si marcheaza lectia ca finalizata in primul tab.
3. In al doilea tab, sumarul se actualizeaza automat: 1 din 2 activitati finalizate si 90 de minute ramase.
4. Schimba metoda de calcul in sumar. Progresul este 50% dupa numarul activitatilor si 10% dupa durata.
