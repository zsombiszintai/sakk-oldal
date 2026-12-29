import { auth } from './auth.svelte.js';

export const categories = { BULLET:'Bullet', BLITZ:'Blitz', RAPID:'Rapid' };
export type Category = keyof typeof categories;
export type Outcome = 'win' | 'draw' | 'loss';
type Profile = {
	ratings: Record<Category, number>;
	totals: Record<Outcome,number>;
	recent: { date:string; opponent:string; white:boolean; control:string; outcome:Outcome;
		delta:number | null; opponentRating:number | null }[];
};

export const profile = $state<{ data?:Profile; error:boolean; loading:boolean }>({error:false, loading:false});
let version = 0;

export async function refreshProfile() {
	const request = ++version;
	profile.error = false;
	profile.loading = true;
	try {
		const token = await auth.getAccessToken();
		if (!token) throw Error();
		const response = await fetch('/api/game', {
			method:'POST', headers: { Authorization:'Bearer '+token, 'Content-Type':'application/json' },
			body: JSON.stringify({action:'profile'}), signal:AbortSignal.timeout(6000)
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
