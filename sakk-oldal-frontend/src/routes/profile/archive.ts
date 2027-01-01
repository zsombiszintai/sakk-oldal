import { auth } from '#lib/auth.svelte.js';

export async function api<T>(path:string, method='GET', data?:unknown):Promise<T> {
    const token = await auth.getAccessToken();
    if (!token) throw Error();
    const response = await fetch('/profile/'+path, {
        method, headers:{Authorization:'Bearer '+token,'Content-Type':'application/json'},
        body: JSON.stringify(data), signal: AbortSignal.timeout(8000)
    });
    if (!response.ok) throw Error();
    return response.status === 204 ? undefined as T : response.json();
}
