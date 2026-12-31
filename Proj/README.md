# Storyboard Studio

*Plan a short film shot by shot: sketch every frame, mark the props and characters in it,
and let the app work out the runtime and the props budget.*

Individual project for the Design Patterns course, UVT. 
Spring Boot REST API, PostgreSQL database in the cloud and a plain HTML/JavaScript interface.

## Overview

A film is organised as a tree: **Film → Scene → Shot**. Each shot has a pixel sketch drawn
directly in the app, stage directions and dialogue lines, and markers that place props and
characters on the sketch. From that tree the app computes the film's runtime, how many copies
of each prop are needed and what they cost, and where every character appears.

## How to use

The interface is in Romanian; every tool button shows its name as a tooltip. A typical session:

1. **Create a film.** On the home page fill in **Film nou**: a title and, optionally, a budget cap
   in RON. The film opens right away.
2. **Build the catalog.** On the film page, under **Recuzită**, add the props with their price and
   type (**Obiect** for an object, **Fundal** for a background). Under **Personaje**, add the
   characters.
3. **Add scenes.** At the bottom of the film page, enter the scene title and an optional
   description, then **Adaugă scena**. Each scene appears as a film strip.
4. **Add shots.** In the last frame of a scene's strip, type the shot title and its duration in
   seconds, then press **+**.
5. **Open the shot editor.** Click any frame of a strip.
6. **Draw the sketch.** Pick the brush or the eraser in the toolbar on the left and the size
   (one cell or 3×3 cells), then draw on the grid. Undo reverts the last stroke, the clear button
   empties the grid. Press **save**: unsaved changes are shown in red under the drawing, and the
   app asks before you leave a shot with unsaved changes.
7. **Place markers.** In the **Markere** panel on the right, choose a prop or a character, then
   click on the drawing where it appears. Markers can be removed from the list under the chips.
   A shot accepts one background, and a marker that would exceed the budget cap is refused with
   an explanation.
8. **Write directions and dialogue.** In **Indicații și replici**, choose **Indicație** for a
   stage direction or **Replică** for a line (optionally picking who says it), then add it.
   Texts can be added to any shot at any time.
9. **Move between shots** with the arrows at the top of the editor, or go back to the film with
   the arrow on the left.
10. **Check the numbers.** The **Fișa filmului** panel on the film page shows the runtime, the
    props budget against the cap, the props that are not used, and the lines and shots of each
    character.
11. **Watch the storyboard.** Switch the film page to **Storyboard** to see every frame left to
    right, grouped by scene, with its directions, dialogue, characters and props underneath.
12. **Export or import.** The download icon on the film page saves the whole film as JSON;
    **Importă un film exportat** on the home page loads such a file as a new film.

### Interface levels

1. **Films** (`#/`): the list of films and the form for a new one.
2. **Film** (`#/film/{id}`): scenes as film strips, the film sheet (runtime, props budget,
   characters), the props and the characters. **Storyboard** mode (`#/film/{id}/storyboard`)
   lays the frames out left to right with their texts underneath.
3. **Shot editor** (`#/film/{id}/shot/{id}`): the 160×90 drawing grid, the tools, the markers and
   the shot's directions and dialogue.

Each level has its own address, so the browser's Back button works. The page updates itself
through server-sent events when the data changes, without interrupting typing or drawing.

## How it works

### Tree structure

```
Film
└── Scene                  (title, description)
    └── Shot               (title, duration in seconds)
        ├── StageDirection (text)
        ├── DialogueLine   (text, optional character from the catalog)
        ├── Sketch         (160×90 grid, stored as bits)
        └── Marker         (x, y cell → Prop or CastMember)

Per-film catalog, referenced from markers and dialogue lines:
Prop       (title, details, price, type PROP | BACKGROUND)
CastMember (name)
```

The required tree is Film → Scene → Shot. The catalog is a separate structure referenced from
the leaves; it is not part of the tree.

### Sketch

Every shot has a fixed 160×90 grid (16:9). The brush turns cells black, the eraser turns them
white. A drawing is stored as 1800 bytes in base64 (about 2.4 KB). Cell `(x, y)` is bit
`y·160 + x`, most significant bit first. Fast mouse movements are filled in with Bresenham's
line algorithm, so lines have no gaps.

### Budget

For each prop, the number of copies needed is the largest number of its markers inside a single
shot, and its cost is that number × price (a purchase cost, paid once). Example: a car costs
200 RON, it appears once in shot 1 and twice in shot 2, so 2 × 200 = 400 RON.

### Summary

Total runtime and runtime per scene; quantity and cost of every prop; total cost compared with
the film's budget cap; props defined but never used; for each character, the number of lines and
the scenes and shots where they appear.

## Design patterns

| Pattern | Problem it solves | Implementation |
|---|---|---|
| Composite | The tree has different kinds of nodes that must be handled the same way | `StoryNode` (`getLabel`, `getChildren`, `accept`): nodes `Film`, `Scene`, `Shot`; leaves `ShotText` (`StageDirection`, `DialogueLine`), `Sketch`, `Marker` |
| Visitor | Several computations over the same tree, without putting that logic in the entities | `StoryVisitor` + `accept()`; `RuntimeVisitor`, `BudgetVisitor` (also used by budget validation), `CastVisitor`, `StoryboardVisitor`, `ExportVisitor` |
| Command | Every operation goes through one place that opens the transaction and triggers notifications | `AddSceneCommand`, `AddMarkerCommand` etc. + `SyncCommandExecutor` |
| Chain of Responsibility | A marker must satisfy independent rules, checked in order | `InsideGridValidator` → `BelongsToFilmValidator` → `SingleBackgroundValidator` → `BudgetCapValidator` |
| Observer | The interface and the summary must reflect changes immediately | `StoryboardSubject` notifies `SseObserver` after every command that changes data, only after commit |
| Template Method (secondary) | Adding any text to a shot follows the same steps | `AddTextCommand` with `createText()` implemented by the direction and dialogue subclasses |

## REST API

| Operation | Endpoint |
|---|---|
| Film: add / view / delete | `POST /films`, `GET /films`, `GET /films/{id}` (full tree), `DELETE /films/{id}` |
| Scene: add / view / delete | `POST /films/{id}/scenes`, `GET /scenes/{id}`, `DELETE /scenes/{id}` |
| Shot: add / view / delete | `POST /scenes/{id}/shots`, `GET /shots/{id}`, `DELETE /shots/{id}` |
| Shot texts: add / delete | `POST /shots/{id}/directions`, `POST /shots/{id}/dialogue`, `DELETE /texts/{id}` |
| Sketch: save / view / delete | `PUT /shots/{id}/sketch`, `GET /shots/{id}/sketch`, `DELETE /shots/{id}/sketch` |
| Props: add / view / delete | `POST /films/{id}/props`, `GET /films/{id}/props`, `DELETE /props/{id}` |
| Characters: add / view / delete | `POST /films/{id}/cast`, `GET /films/{id}/cast`, `DELETE /cast/{id}` |
| Markers: add / view / delete | `POST /shots/{id}/markers`, `GET /shots/{id}/markers`, `DELETE /markers/{id}` |
| **Summary** | `GET /films/{id}/summary` |
| Storyboard (all frames, in order) | `GET /films/{id}/storyboard` |
| Export / import a whole film (JSON) | `GET /films/{id}/export`, `POST /films/import` |
| Live updates | `GET /events` (SSE) |

Invalid data is rejected with status 400 and an `error` message, and nothing is saved. Titles and names
have at most 255 characters, descriptions and texts at most 2000, and amounts must be below 10 billion.

## How to run

**Prerequisites:** JDK 17. Gradle is not needed separately; the project uses the Gradle wrapper.

The application uses a PostgreSQL database hosted on another machine, in the cloud
([Neon](https://neon.com)). A local H2 database is available as an alternative.

**With the remote database** (default)

1. Create the file `storyboard-db.properties` in your user folder (`C:\Users\<name>` on Windows,
   `~` on macOS / Linux). It stays outside the repository, because it holds the password:

   ```properties
   storyboard.db.url=jdbc:postgresql://<host>/storyboard?sslmode=require
   storyboard.db.test-url=jdbc:postgresql://<host>/storyboard_test?sslmode=require
   storyboard.db.username=<user>
   storyboard.db.password=<password>
   ```

2. In the root folder of the repository run `.\gradlew.bat :Proj:bootRun`
   (macOS / Linux: `./gradlew :Proj:bootRun`), or run `StoryboardStudioApplication` from IntelliJ.
   The tables are created at the first start.
3. Open `http://localhost:8081` once the log shows `Started StoryboardStudioApplication`.
4. Stop it with Ctrl+C in the terminal.

**With the local database**, no account or file needed:
`.\gradlew.bat :Proj:bootRun --args='--spring.profiles.active=local'`

Data is kept in `~/h2db/storyboarddb`. To inspect it, open `http://localhost:8081/h2-console` with
JDBC URL `jdbc:h2:file:~/h2db/storyboarddb;AUTO_SERVER=TRUE`, user `sa` and an empty password.
To move a film between the two databases, use Export and Import in the interface.

**Tests** (JUnit)

| Command | What it runs |
|---|---|
| `.\gradlew.bat :Proj:test` | All tests, on an in-memory H2 database |
| `.\gradlew.bat :Proj:unitTest` | Only the unit tests, without Spring or a database (repositories are mocked with Mockito) |
| `.\gradlew.bat :Proj:validationTest` | Only the validation tests: the running application is checked over HTTP, one scenario per requirement (R1 to R10), plus invalid data |
| `.\gradlew.bat :Proj:regressionTest` | Only the non-regression tests, on H2 |
| `.\gradlew.bat :Proj:cloudRegressionTest` | The same non-regression tests, on the remote `storyboard_test` database |

The non-regression tests build a film through the API and compare the responses with the ones
recorded before the database was moved (`src/test/resources/regression`). Tests never touch the
application's data. The report is written to `Proj/build/reports/tests/test/index.html`.

**Default film:** on startup, if the database has no films, the app imports
`src/main/resources/seed/default-film.json`, a film exported from the app.
Set `storyboard.seed.enabled=false` to turn this off.

## Technologies

Spring Boot 4, Spring Data JPA, PostgreSQL, H2, Gradle, Java 17. The interface is plain HTML, CSS and
JavaScript, without a framework; drawing uses the canvas element.

Icons: [Material Symbols](https://fonts.google.com/icons) by Google (Apache License 2.0).
Fonts: Archivo and Big Shoulders Display (SIL Open Font License), bundled with the app so the
interface works offline.
