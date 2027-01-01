import { env } from 'node:process';
import { error } from '@sveltejs/kit';

export function numericId(id: string) {
	if (!/^\d+$/.test(id)) error(404);
	return id;
}

export function usernameSegment(name: string) {
	if (!name || name === '.' || name === '..' || name.includes('/')) error(404);
	return encodeURIComponent(name);
}

export async function backend(request: Request, path: string, maxLength = 2048) {
	const authorization = request.headers.get('authorization');
	if (!authorization?.startsWith('Bearer ')) error(401);

	const body = request.method === 'POST' || request.method === 'PUT' ? await request.text() : undefined;
	if (body && body.length > maxLength) error(413);

	const response = await fetch((env.BACKEND_URL || 'http://localhost:8080') + path, {
		method: request.method,
		headers: { authorization, 'content-type': 'application/json' },
		body,
		redirect: 'error',
		signal: AbortSignal.timeout(5500)
	});

	if (response.status === 204) return new Response(null, { status: 204 });
	return new Response(response.body, {
		status: response.status,
		headers: { 'content-type': 'application/json', 'cache-control': 'no-store' }
	});
}
