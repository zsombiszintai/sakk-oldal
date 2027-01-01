# Játszmák és statisztikák

A saját profil **Teljesítmény** és **Játszmáim** része használja az alábbi API-t.
Minden kéréshez a bejelentkezett felhasználó Bearer tokenje kell.
Csak a saját befejezett játszmák érhetők el. A kedvenceket és a jegyzeteket az ellenfél sem látja.

| Metódus | Útvonal | Művelet |
|---|---|---|
| GET | `/api/games` | Saját játszmák, legfrissebb elöl |
| GET | `/api/games/{id}` | Játékosok, eredmény, befejezés oka, kezdőállás és lépések az óraállásokkal |
| GET | `/api/favourites` | Kedvencek a játszmalista szűrőivel |
| POST, DELETE | `/api/favourites/{id}` | Játszma hozzáadása vagy eltávolítása |
| GET, POST | `/api/notes?gameId={id}` | Saját jegyzetek listázása vagy új jegyzet |
| PUT, DELETE | `/api/notes/{id}` | Jegyzet szövegének módosítása vagy törlés |
| GET | `/api/statistics` | Színenkénti győzelmi százalék, leghosszabb győzelmi sorozat, legmagasabb Élő és pontszámok kategóriánként |

## Szűrés

`GET /api/games?result=win&opponent=anna&control=5%2B0&from=2026-01-01&to=2026-12-31&page=0&size=20`

Minden paraméter opcionális. A név részlet is lehet. Az eredmény `win`, `draw` vagy `loss` a saját szemszögedből.
Az időkontroll perc + másodperc, az URL-ben a pluszjel `%2B`. A két dátum a budapesti befejezési napra vonatkozik, mindkét határnap beleszámít.
Az első oldal sorszáma 0, az alapértelmezett méret 20, a maximum 100. A válasz mezői `content`, `totalElements`, `page` és `size`.

## Jegyzetek

Új jegyzethez küldj például `{"body":"Itt jobb lett volna sáncolni.","ply":11}` tartalmú JSON-t.
A `ply` a fél-lépés sorszáma 1-től, így a 11 világos hatodik lépését jelöli. Elhagyható az egész játszmához tartozó jegyzetnél.
Módosításkor csak a `body` mező kell. A szöveg legfeljebb 1000 karakter, és nem lehet üres.
A sikeres írások HTTP 204 választ adnak.

## Számítások

A döntetlen és a vereség megszakítja a győzelmi sorozatot. Ha valamelyik színnel még nincs parti, az arány `null`.
A grafikon a kategória első értékelt játszmája előtti pontszámmal kezdődik, majd minden értékelt parti után egy ponttal bővül.
Értékelt játszma nélkül a csúcsérték `null`.
