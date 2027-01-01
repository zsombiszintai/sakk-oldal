import { auth } from '#lib/auth.svelte.js';

async function request(path: string, method = 'GET', body?: string) {
	const token = await auth.getAccessToken();
	if (!token) throw new Error('Jelentkezz be újra.');
	const response = await fetch(path, {
		method, body, headers: { Accept: 'application/json', Authorization: 'Bearer ' + token, 'Content-Type': 'application/json' },
		signal: AbortSignal.timeout(6000)
	});
	if (response.status === 404) throw new Error('Nincs ilyen játékos.');
	if (!response.ok) throw new Error('A kérés sikertelen. Próbáld újra.');
	return response;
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
			const [list, requests] = await Promise.all([request('/friends'), request('/friends/requests')]);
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
		send: (name: string) => update('/friends/requests/' + encodeURIComponent(name), 'POST'),
		resolve: (id: number, accept: boolean) => update('/friends/requests/' + id, 'PUT', JSON.stringify(accept)),
		remove: (name: string) => update('/friends/remove/' + encodeURIComponent(name), 'DELETE'),
		get names() { return names; },
		get incoming() { return incoming; },
		get outgoing() { return outgoing; },
		get loading() { return loading; },
		get saving() { return saving; },
		get error() { return error; }
	};
}
