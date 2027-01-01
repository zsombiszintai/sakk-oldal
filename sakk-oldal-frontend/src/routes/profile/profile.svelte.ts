import { auth } from '#lib/auth.svelte.js';

export const categories = { BULLET:'Bullet', BLITZ:'Blitz', RAPID:'Rapid' };
export type Category = keyof typeof categories;
export type Outcome = 'win' | 'draw' | 'loss';
export type Profile = {
	ratings: Record<Category, number>;
	totals: Record<Outcome,number>;
	recent: { date:string; opponent:string; white:boolean; control:string; outcome:Outcome;
		delta:number | null; opponentRating:number | null }[];
};

export const profile = $state<{ data?:Profile; error:boolean; loading:boolean }>({error:false, loading:false});
let version = 0;

export function profileLink(username: string) {
	return '/profile?user=' + encodeURIComponent(username);
}

export async function loadPlayer(username: string): Promise<Profile> {
	const token = await auth.getAccessToken();
	if (!token) throw Error('Jelentkezz be újra.');
	const response = await fetch('/profile/player/' + encodeURIComponent(username), {
		headers: { Authorization: 'Bearer ' + token, Accept: 'application/json' }, signal: AbortSignal.timeout(6000)
	});
	if (!response.ok) throw Error(response.status === 404 ? 'Nincs ilyen játékos.' : 'Sikertelen profilbetöltés.');
	return response.json();
}

export async function refreshProfile() {
	const request = ++version;
	profile.error = false;
	profile.loading = true;
	try {
		const token = await auth.getAccessToken();
		if (!token) throw Error();
		const response = await fetch('/profile', {
			headers: { Accept:'application/json', Authorization:'Bearer '+token }, signal:AbortSignal.timeout(6000)
		});
		if (!response.ok) throw Error();
		const data = await response.json();
		if (!data.ratings) throw Error();
		if (request === version) profile.data = data;
	} catch {
		if (request === version) profile.error = true;
	} finally {
		if (request === version) profile.loading = false;
	}
}

export function category(control:string): Category {
	const [minutes,bonus] = control.split('+').map(Number);
	const seconds = minutes*60+40*bonus;
	return seconds < 180 ? 'BULLET' : seconds < 600 ? 'BLITZ' : 'RAPID';
}
