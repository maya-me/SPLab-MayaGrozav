# Storyboard Studio

Proiect individual – Structuri de Proiectare (Design Patterns)

## Descriere

Aplicație pentru planificarea unui film scurt: scenariul se organizează ca arbore
(Film → Scenă → Cadru), cadrele se schițează direct în aplicație, iar recuzita marcată
în cadre determină automat bugetul de producție.

- **Schiță în aplicație.** Fiecare cadru are o grilă fixă de 160×90 celule (16:9).
  Cu pensula (1 celulă sau 3×3) celulele devin negre, cu radiera albe. Desenul se
  salvează ca șir de biți (base64, ~2,4 KB). Nu se folosesc imagini externe.
- **Catalog per film.** Recuzita are titlu, detalii, preț și tip (`PROP` sau `BACKGROUND`).
  Personajele (`CastMember`) au doar nume. Catalogul conține doar informații, fără desene.
- **Markere.** Pe schița unui cadru se plasează markere într-o celulă, fiecare indicând
  un obiect de recuzită sau un personaj care apare în cadru.
- **Scena** conține cadre, în ordine. **Fiecare cadru** își are propriile indicații scenice și
  replici (opțional atribuite unui personaj), adăugate oricând, plus schița și markerele.
- **Buget.** Pentru fiecare obiect, numărul de exemplare necesare este maximul de markere
  ale acelui obiect într-un singur cadru; costul = maxim × preț (cost de achiziție, plătit o dată).
  Ex.: mașină 200 RON, 1 marker în cadrul 1, 2 în cadrul 2 → 2 × 200 = 400 RON.

## Structura de arbore

```
Film
└── Scene                  (titlu, descriere)
    └── Shot               (titlu, durată în secunde)
        ├── StageDirection (text)
        ├── DialogueLine   (text, personaj opțional din catalog)
        ├── Sketch         (grilă 160×90, biți)
        └── Marker         (x, y în celule → Prop sau CastMember)

Catalog lateral (per film, referit din Marker și DialogueLine):
Prop (titlu, detalii, preț, tip PROP | BACKGROUND)
CastMember (nume)
```

Arborele cerut este Film → Scene → Shot. Catalogul este o structură separată,
referită din frunze; nu face parte din arbore.

## Funcționalități (add / view / delete / summary)

| Operație | Endpoint |
|---|---|
| Film: add / view / delete | `POST /films`, `GET /films`, `GET /films/{id}` (arbore complet), `DELETE /films/{id}` |
| Scenă: add / view / delete | `POST /films/{id}/scenes`, `GET /scenes/{id}`, `DELETE /scenes/{id}` |
| Cadru: add / view / delete | `POST /scenes/{id}/shots`, `GET /shots/{id}`, `DELETE /shots/{id}` |
| Texte cadru: add / delete | `POST /shots/{id}/directions`, `POST /shots/{id}/dialogue`, `DELETE /texts/{id}` |
| Schiță cadru: salvare / view / ștergere | `PUT /shots/{id}/sketch`, `GET /shots/{id}/sketch`, `DELETE /shots/{id}/sketch` |
| Recuzită: add / view / delete | `POST /films/{id}/props`, `GET /films/{id}/props`, `DELETE /props/{id}` |
| Personaje: add / view / delete | `POST /films/{id}/cast`, `GET /films/{id}/cast`, `DELETE /cast/{id}` |
| Markere: add / view / delete | `POST /shots/{id}/markers`, `GET /shots/{id}/markers`, `DELETE /markers/{id}` |
| **Summary** | `GET /films/{id}/summary` |
| Storyboard (toate cadrele, în ordine) | `GET /films/{id}/storyboard` |
| Export / import film complet (JSON) | `GET /films/{id}/export`, `POST /films/import` |
| Actualizări live | `GET /events` (SSE) |

**Summary** conține: durata totală și pe scenă; necesarul și costul fiecărui obiect de
recuzită; costul total comparat cu plafonul de buget al filmului; recuzita definită dar
nefolosită; pentru fiecare personaj, numărul de replici și scenele/cadrele în care apare.

## Design patterns

| Pattern | Problema rezolvată | Implementare |
|---|---|---|
| Composite | Arborele are noduri eterogene tratate uniform | `StoryNode` (`getLabel`, `getChildren`, `accept`): noduri `Film`, `Scene`, `Shot`; frunze `ShotText` (`StageDirection`, `DialogueLine`), `Sketch`, `Marker` |
| Visitor | Calcule multiple pe același arbore, fără logică în entități | `StoryVisitor` + `accept()`; `RuntimeVisitor`, `BudgetVisitor` (folosit și de validarea bugetului), `CastVisitor`, `StoryboardVisitor`, `ExportVisitor` |
| Command | Toate operațiile trec printr-un singur punct, care deschide tranzacția și declanșează notificările | `AddSceneCommand`, `AddMarkerCommand` etc. + `SyncCommandExecutor` |
| Chain of Responsibility | Un marker trebuie să respecte reguli independente | `InsideGridValidator` → `BelongsToFilmValidator` → `SingleBackgroundValidator` → `BudgetCapValidator` |
| Observer | UI-ul și summary-ul reflectă imediat modificările | `StoryboardSubject` notifică `SseObserver` după fiecare comandă care modifică date, abia după commit |
| Template Method (secundar) | Adăugarea oricărui text într-un cadru are aceiași pași | `AddTextCommand` cu `createText()` implementat de subclasele pentru indicație și replică |

## Decizii și cazuri limită

- Rezoluția grilei este fixă (160×90) și nu se poate schimba.
- Ștergerea în arbore se face în cascadă în jos: filmul își șterge scenele și catalogul,
  scena își șterge cadrele, cadrul își șterge textele, schița și markerele.
- Ștergerea unui `Prop` / `CastMember` folosit în markere sau replici este refuzată
  (HTTP 409, cu lista locurilor unde e folosit); nu se face ștergere în cascadă.
- Un marker care ar depăși plafonul de buget (`budgetCap`, opțional, pe film) este refuzat.
- Un cadru are cel mult un background.
- Un marker indică exact un obiect de recuzită sau un personaj, din catalogul aceluiași film;
  personajul unei replici trebuie să fie tot din filmul scenei.
- Validări (HTTP 400): titluri și texte nevide, durata cadrului > 0, preț ≥ 0, plafon ≥ 0,
  schița exact 160×90 celule; resursele inexistente dau HTTP 404.
- Markerele sunt independente de schiță: redesenarea schiței nu le mută.
- Indicațiile și replicile aparțin cadrului: ștergerea cadrului le șterge și pe ele. Ce privește
  toată scena se scrie în descrierea scenei.
- Desenul umple celulele dintre două poziții consecutive ale mouse-ului (Bresenham),
  ca liniile trase rapid să nu aibă goluri.

## Limitări cunoscute (out of scope)

- Recuzită consumabilă / distrusă (ex. mașina avariată într-o scenă anterioară).
- Costuri cu actori, locații, zile de filmare.
- Autentificare, utilizatori multipli.

## Interfață

Interfața are trei niveluri, fiecare cu adresa lui (butonul Înapoi al browserului funcționează):

1. **Filme** (`#/`): lista filmelor și formularul pentru un film nou.
2. **Film** (`#/film/{id}`): fiecare scenă e o bandă de film cu cadrele ei (schițele în miniatură), plus fișa
   filmului (durată, buget, personaje), recuzita și personajele. Modul **Storyboard**
   (`#/film/{id}/storyboard`) arată cadrele de la stânga la dreapta, cu indicațiile, replicile,
   personajele și obiectele sub fiecare cadru.
3. **Editor de cadru** (`#/film/{id}/shot/{id}`): desenul încadrat în bandă de film, unelte cu iconițe
   (pensulă, radieră, marker, grosime 1×1 sau 3×3, anulare, golire, salvare), marcarea obiectelor și
   personajelor prin click, indicațiile și replicile cadrului, navigare la cadrul anterior / următor.

Pagina se actualizează singură prin SSE când datele se schimbă, fără să întrerupă scrisul sau desenul.
Iconițele sunt Material Symbols (Google, licență Apache 2.0), iar fonturile Archivo și Big Shoulders
Display (licență OFL) sunt incluse în aplicație, deci interfața funcționează și fără internet.

## Film implicit

La pornire, dacă baza de date nu conține niciun film, aplicația importă filmul din
`src/main/resources/seed/default-film.json` (un export făcut din aplicație). Comportamentul se
poate opri cu `storyboard.seed.enabled=false`. Testele folosesc o bază separată, în memorie,
fără filmul implicit.

## Rulare

- Aplicația: `.\gradlew.bat :Proj:bootRun` (sau `StoryboardStudioApplication` din IntelliJ),
  apoi `http://localhost:8081`.
- Testele (161, JUnit): `.\gradlew.bat :Proj:test`.
- Consola bazei de date: `http://localhost:8081/h2-console`, JDBC URL
  `jdbc:h2:file:~/h2db/storyboarddb;AUTO_SERVER=TRUE`, user `sa`, fără parolă.

## Tehnologii

Spring Boot 4, Spring Data JPA, H2 (fișier), Gradle, Java 17; interfață HTML + JavaScript
simplu (canvas pe grilă), fără framework.