import { browser } from '$app/env';
import type Keycloak from 'keycloak-js';

let client: Keycloak | undefined;
let initialization: Promise<void> | undefined;
let authenticated = $state(false);
let loading = $state(true);
let pending = $state(false);
let error = $state<string | null>(null);
let username = $state('');

async function initialize() {
	if (!browser) return;
	initialization ??= (async () => {
		try {
			const { default: KeycloakClient } = await import('keycloak-js');
			client = new KeycloakClient({
				url: import.meta.env.VITE_KEYCLOAK_URL || 'https://auth.zsomborszintai.com',
				realm: import.meta.env.VITE_KEYCLOAK_REALM || 'sakk-realm',
				clientId: import.meta.env.VITE_KEYCLOAK_CLIENT_ID || 'sakk-frontend'
			});
			const sync = () => {
				authenticated = !!client?.authenticated;
				username = client?.tokenParsed?.preferred_username ?? '';
			};
			client.onAuthSuccess = sync;
			client.onAuthRefreshSuccess = sync;
			client.onAuthLogout = sync;
			client.onAuthRefreshError = () => {
				client?.clearToken();
				error = 'A munkamenet lejárt. Jelentkezz be újra.';
			};
			client.onTokenExpired = () => {
				void client?.updateToken(30).catch(() => {
					client?.clearToken();
					error = 'A munkamenet lejárt. Jelentkezz be újra.';
				});
			};
			await client.init({
				onLoad: 'check-sso',
				pkceMethod: 'S256',
				checkLoginIframe: false,
				silentCheckSsoRedirectUri: window.location.origin + '/silent-check-sso.html',
				silentCheckSsoFallback: false,
				redirectUri: window.location.origin + '/dashboard'
			});
			sync();
		} catch {
			error = 'Nem sikerült kapcsolódni a bejelentkezéshez. Próbáld újra később.';
		} finally {
			loading = false;
		}
	})();
	return initialization;
}

async function action(kind: 'login' | 'register' | 'logout') {
	await initialize();
	if (!client || error || pending) return;
	pending = true;
	try {
		const redirectUri = window.location.origin + '/dashboard';
		if (kind === 'logout') await client.logout({ redirectUri });
		else if (kind === 'register') await client.register({ redirectUri });
		else await client.login({ redirectUri });
	} catch {
		error = 'Nem sikerült elindítani a műveletet. Töltsd újra az oldalt, és próbáld újra.';
		pending = false;
	}
}

export const auth = {
	get authenticated() { return authenticated; },
	get loading() { return loading; },
	get pending() { return pending; },
	get error() { return error; },
	get username() { return username; },
	initialize,
	login: () => action('login'),
	register: () => action('register'),
	logout: () => action('logout'),
	async getAccessToken(): Promise<string | undefined> {
		await initialize();
		if (!client?.authenticated) return undefined;
		try {
			await client.updateToken(30);
			return client.token;
		} catch {
			client.clearToken();
			error = 'A munkamenet lejárt. Jelentkezz be újra.';
			return undefined;
		}
	}
};
