# Product search

Spring Boot 3.5 search API (Java 21, MongoDB) and a React 19 + Bootstrap search page.

## Run

Needs JDK 21, Maven 3.9+, Node 22 and Docker.

&#x20;   docker compose up -d
    cd backend \&\& mvn spring-boot:run          # http://localhost:8080
    cd frontend \&\& npm ci \&\& npm run dev       # second terminal, http://localhost:5173


The first API start seeds 50,007 products.

## Test

&#x20;   cd backend \&\& mvn test
    cd frontend \&\& npm run build


## API

`GET /api/products/search?q=alpha\&category=TOOLS\&page=0\&size=2`

## Decisions and limits

* Prefix search is a range on `nameKey`, so input is never treated as a regex.
* Two compound indexes match the filter and sort. Each search also runs an exact count.
* Login, admin features and deployment are out of scope, as the brief asked.
* Tests mock MongoDB; there are no integration or UI tests, and performance was not measured.

## AI use and checks

Built with Claude (AI assistant), using the Greenfield spec's search requirements.
The starter repository was not cloned or run.
What I checked: ran the API and UI on Windows with a local MongoDB installation instead of Docker; tried prefix search, category filter, pagination and "A+B"; ran SearchControllerTest.

