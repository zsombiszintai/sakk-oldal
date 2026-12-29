# Dokploy – sakk.zsomborszintai.com

A `development/compose.yml` a teljes telepítés fájlja, a Cityscape projekt
felépítését követve: `frontend-service`, `backend-service`, `pg-db` és saját
`shared_network`. A mappanév történeti; ez nem localhostos konfiguráció.

## Dokploy beállítás

1. Hozz létre külön **Docker Compose** alkalmazást a sakkprojekt repójához.
2. Compose Path: `./development/compose.yml`. A build context a repóból
   elérhető két testvérmappa: `sakk-oldal-frontend` és `sakk-oldal-backend`.
3. Az **Environment** mezőbe másold a [változómintát](.env.example), és cseréld
   le a `SAKK_DB_PASSWORD` értékét hosszú, véletlen jelszóra. A szerveren nem
   kell kézzel `.env` fájlt létrehozni. A Compose explicit módon továbbítja a
   szükséges változókat, a DB-jelszó nem kerül a frontendbe.
4. A **Domains** fülön add meg az alábbi két útvonalat, HTTPS-sel és
   Let's Encrypt tanúsítvánnyal:

| Host | Path | Service | Container Port | Strip Path |
| --- | --- | --- | --- | --- |
| `sakk.zsomborszintai.com` | `/` | `frontend-service` | `3000` | kikapcsolva |
| `sakk.zsomborszintai.com` | `/api` | `backend-service` | `8080` | kikapcsolva |

Az `/api` előtag maradjon meg a backendhez továbbított kérésekben.
A `POST /api/game` kezeli a párosítást, a szobákat és a játékot. Ha csak a
frontend domainjét állítod be, a Node szerver továbbítja ezt a kérést a
Spring Bootnak. A lépés ellenőrzéséhez a backend a belső hálózaton hívja a
`sakk-internal-frontend:3000/api/rules` végpontot. A frontend a
`sakk-internal-backend:8080` címen éri el a backendet. Ezek a hálózati
álnevek csak a sakkprojekt saját `shared_network` hálózatán élnek.
A Dokploy Domains mezőiben továbbra is a táblázatban szereplő szolgáltatásneveket használd.

5. A DNS-ben a `sakk.zsomborszintai.com` mutasson a Dokploy szerverre.
6. Ellenőrizd a Keycloak kliensbeállításait a
   [Keycloak leírás](../sakk-oldal-frontend/KEYCLOAK.md) alapján, majd deploy.

A domainhez a Dokploy készíti a Traefik-szabályokat. A Compose nem köt host
portokat, ezért nem ütközik a Cityscape 3000/8080 portjaival.
A frontend `ORIGIN` értéke `https://sakk.zsomborszintai.com`.
A `VITE_KEYCLOAK_*` változók nyilvános buildbeállítások; módosításuk után
újra kell buildelni a frontend image-et. A `KEYCLOAK_ISSUER_URI` backend
futásidejű változó, a frontendben beállított realm issuerével egyezzen.

## Külön adatbázis

- PostgreSQL 18, adatbázis: `sakk_db`, felhasználó: `sakk`.
- A backend címe: `jdbc:postgresql://pg-db:5432/sakk_db`, kizárólag Docker-hálózaton.
- Saját Compose-kötet: `sakk_postgres_data`, a Dokploy Compose-projektjének
  előtagjával. Nincs külső Cityscape-kötet, megosztott adatbázis vagy fix konténernév.
- A Flyway automatikusan alkalmazza a V1 és V2 migrációkat. A Hibernate
  ellenőrzi a sémát (`validate`).
- A backend megvárja az adatbázis healthcheckjét. Az API Keycloak JWT-t kér;
  a Keycloak továbbra is a meglévő `auth.zsomborszintai.com` szolgáltatás.
- Újratelepítéskor az adatok megmaradnak. A kötet törlése adatvesztés;
  az adatbázis kötetére külön Dokploy-mentést állíts be.
- A jelszó Environment mezőbeli módosítása meglévő adatbázis-kötetnél nem
  módosítja automatikusan a PostgreSQL-felhasználó jelszavát.

Ez a migráció üres sakkadatbázishoz készült. Ha már létrehoztál benne
Hibernate-táblákat, telepítés előtt külön baseline/migráció szükséges.

## Ellenőrzés telepítés után

- A Dokploy logban a PostgreSQL kész állapotot, a backend sikeres Flyway
  migrációt és alkalmazásindulást jelezzen.
- A `https://sakk.zsomborszintai.com` töltse be a dashboardot.
- A bejelentkezés és kijelentkezés ugyanide térjen vissza.
- A `https://sakk.zsomborszintai.com/api/...` token nélkül 401-et adjon.
- Két külön böngészőprofilban két külön fiókkal nyisd meg a `/game` oldalt.
  Válassz azonos időbeosztást és indíts ellenfélkeresést mindkét ablakban.
  Próbáld ki a lépéseket, az oldalfrissítést és a feladást. Új partinál
  az egyik játékos létrehozhat privát szobát, a másik a kóddal beléphet.

## Helyi integrációs teszt

A frontend mappájában futtasd az `npm ci`, majd az `npm run build` parancsot
Node 24-gyel. A backend mappájában a `mvn "-DliveGame=true" test` parancs
Java 17-tel elindítja a Node szervert a 39122-es porton és a Spring Bootot
egy szabad porton. A teszt H2-t és helyettesített JWT-dekódert használ.

Források: [Dokploy Compose domainkezelés](https://docs.dokploy.com/docs/core/docker-compose/domains),
[Dokploy környezeti változók](https://docs.dokploy.com/docs/core/docker-compose),
[SvelteKit Node adapter](https://svelte.dev/docs/kit/adapter-node).
