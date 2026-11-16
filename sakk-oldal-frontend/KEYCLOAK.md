# Keycloak bejelentkezés

A `/` cím a `/dashboard` oldalra irányít. A dashboard oldalsávjának
Bejelentkezés gombja közvetlenül a Keycloakra visz; a belépési felületet
a realmben beállított Keycloakify téma adja. Sikeres belépés és kijelentkezés
után a dashboardra térünk vissza. Külön `/login` oldal nincs.

## Frontend konfiguráció

A Dokploy Environment mezőjében add meg az alábbi változókat. A Compose
build argumentumként továbbítja őket a frontend Docker-buildjéhez.

Alapértékek (környezeti változó nélkül is ezeket használja):

```dotenv
VITE_KEYCLOAK_URL=https://auth.zsomborszintai.com
VITE_KEYCLOAK_REALM=sakk-realm
VITE_KEYCLOAK_CLIENT_ID=sakk-frontend
```

Ezek nyilvános, build idejű beállítások. Módosítás után a fejlesztői szervert
újra kell indítani, éles környezethez új build kell. Client secret nincs a frontendben.
A realm és a kliens létrehozását az alkalmazáskód nem végzi el.

## Keycloak adminbeállítások

Hozz létre egy `sakk-realm` realmet és benne egy OpenID Connect
`sakk-frontend` klienst. Meglévő realm használatakor a fenti realmértéket írd át.

- Client authentication: **Off** (public client).
- Standard flow: **On**.
- Implicit flow és Direct access grants: **Off**.
- PKCE Code Challenge Method: **S256**.
- Root URL és Home URL: `https://sakk.zsomborszintai.com`.
- Valid Redirect URIs (külön bejegyzések):
  - `https://sakk.zsomborszintai.com/dashboard`
  - `https://sakk.zsomborszintai.com/silent-check-sso.html`
- Valid post logout redirect URIs:
  - `https://sakk.zsomborszintai.com/dashboard`
- Web Origins:
  - `https://sakk.zsomborszintai.com`
- Realm Settings → Login → User registration: **On**, hogy a regisztrációgomb működjön.

## Működés és ellenőrzés

A klienshook a router indulása előtt inicializálja a Keycloakot.
Authorization Code + PKCE folyamatot használunk. A tokenek csak memóriában
élnek. Az `auth.getAccessToken()` frissítést végez a későbbi backendkérésekhez;
a Spring backend az issuer alapján ellenőrzi a JWT-ket. Az issuer beállítása
`KEYCLOAK_ISSUER_URI`, alapból `https://auth.zsomborszintai.com/realms/sakk-realm`.

A silent SSO segít visszaállítani a munkamenetet frissítéskor. Ha a böngésző
tiltja ezt, a Bejelentkezés gombbal lehet visszatérni a Keycloak munkamenethez.

```powershell
npm run check
npm run build
```

A realm/kliens beállítása után ellenőrizd: bejelentkezés, megszakított
bejelentkezés, regisztráció, oldalfrissítés és kijelentkezés. Élesben ugyanezt
a HTTPS domainen. A frontend Node adapterrel fut Dockerben; a HTTPS/DNS
beállításait a [Dokploy leírás](../development/README.md) tartalmazza.

Forrás: https://www.keycloak.org/securing-apps/javascript-adapter
