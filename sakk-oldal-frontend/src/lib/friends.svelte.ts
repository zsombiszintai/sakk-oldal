import { auth } from './auth.svelte.js';
import type { Profile } from './profile.svelte.js';

export function profileLink(username: string) {
	return '/profile?user=' + encodeURIComponent(username);
}

async function request(path: string, method = 'GET', body?: string) {
	const token = await auth.getAccessToken();
	if (!token) throw new Error('Jelentkezz be újra.');
	const response = await fetch(path, {
		method, body, headers: { Authorization: 'Bearer ' + token, 'Content-Type': 'application/json' },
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

type Pending = { id: number; sender: string; recipient: string };

export function createFriends() {
	let names = $state<string[]>([]);
	let pending = $state<Pending[]>([]);
	const incoming = $derived(pending.filter(r => r.recipient === auth.username));
	const outgoing = $derived(pending.filter(r => r.sender === auth.username));
	let loading = $state(true);
	let saving = $state(false);
	let error = $state('');

	async function load() {
		loading = true;
		error = '';
		try {
			const [list, requests] = await Promise.all([request('/api/friends'), request('/api/friendrequest')]);
			names = await list.json();
			pending = await requests.json();
		} catch {
			error = 'Nem sikerült betölteni a barátlistát.';
		} finally {
			loading = false;
		}
	}

	$effect(() => {
		if (auth.authenticated) void load();
		else { names = []; pending = []; }
	});

	async function update(path: string, method: string, body?: string) {
		if (saving || loading) return;
		saving = true;
		try {
			await request(path, method, body);
			await load();
		} catch {
			error = 'A módosítás sikertelen. Frissítsd a barátlistát.';
		} finally {
			saving = false;
		}
	}

	return {
		load,
		send: (name: string) => update('/api/friendrequest/' + encodeURIComponent(name), 'POST'),
		resolve: (id: number, accept: boolean) => update('/api/friendrequest/' + id, 'PUT', JSON.stringify(accept)),
		remove: (name: string) => update('/api/friends/' + encodeURIComponent(name), 'DELETE'),
		get names() { return names; },
		get incoming() { return incoming; },
		get outgoing() { return outgoing; },
		get loading() { return loading; },
		get saving() { return saving; },
		get error() { return error; }
	};
}
