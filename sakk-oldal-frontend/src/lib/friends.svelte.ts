import { auth } from './auth.svelte.js';
import type { Profile } from './profile.svelte.js';

export function profileLink(username: string) {
	return '/profile?user=' + encodeURIComponent(username);
}

async function request(path: string, method = 'GET') {
	const token = await auth.getAccessToken();
	if (!token) throw new Error('Jelentkezz be újra.');
	const response = await fetch(path, {
		method, headers: { Authorization: 'Bearer ' + token, 'Content-Type': 'application/json' },
		signal: AbortSignal.timeout(6000)
	});
	if (response.status === 404) throw new Error('Nincs ilyen játékos.');
	if (!response.ok) throw new Error('A kérés sikertelen. Próbáld újra.');
	return response;
}

export async function loadPlayer(username: string): Promise<Profile> {
	const response = await request('/api/profile/' + encodeURIComponent(username));
	return response.json();
}

export function createFriends() {
	let names = $state<string[]>([]);
	let loading = $state(true);
	let saving = $state(false);
	let error = $state('');

	async function load() {
		loading = true;
		error = '';
		try {
			const response = await request('/api/friends');
			names = await response.json();
		} catch {
			error = 'Nem sikerült betölteni a barátlistát.';
		} finally {
			loading = false;
		}
	}

	$effect(() => {
		if (auth.authenticated) void load();
		else names = [];
	});

	async function update(username: string, add: boolean) {
		if (saving || loading) return;
		saving = true;
		error = '';
		try {
			await request('/api/friends/' + encodeURIComponent(username), add ? 'PUT' : 'DELETE');
			names = add ? [...names, username].sort() : names.filter(name => name !== username);
		} catch {
			error = 'Nem sikerült módosítani a barátlistát.';
		} finally {
			saving = false;
		}
	}

	return {
		load, update,
		get names() { return names; },
		get loading() { return loading; },
		get saving() { return saving; },
		get error() { return error; }
	};
}
