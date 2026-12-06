# Frontend - Planuri de invatare

Aplicatie Angular 21 cu HTML si CSS simple.

## Pornire

Din directorul `Proj/frontend`:

1. Ruleaza `npm install` pentru instalarea dependentelor.
2. Ruleaza `npm start` pentru pornirea serverului de dezvoltare.
3. Deschide http://localhost:4200 in browser.

Pentru generarea versiunii de productie, ruleaza `npm run build`.

## Conectarea la backend

Porneste separat backendul Spring Boot pe portul 8080.
Clientul HTTP Angular este configurat in `src/app/app.config.ts`.
In dezvoltare, cererile catre `/api/**` sunt redirectionate catre
`http://localhost:8080`, conform fisierului `proxy.conf.json`.
Prefixul `/api` este pastrat in cererea trimisa catre backend.

In aceasta etapa este afisata doar pagina initiala. Endpointurile REST si
operatiile pentru planuri vor fi adaugate in etapele urmatoare.
Configuratia proxy este folosita doar de serverul de dezvoltare Angular.
