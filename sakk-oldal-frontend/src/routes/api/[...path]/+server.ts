import { env } from 'node:process';
import { error } from '@sveltejs/kit';
import type { RequestHandler } from './$types';

const routes: Record<string, string[]> = {
	game: ['POST'],
	profile: ['GET'],
	'profile/:username': ['GET'],
	friends: ['GET'],
	'friends/:username': ['DELETE'],
	friendrequest: ['GET'],
	'friendrequest/:username': ['POST', 'PUT']
};

const forward: RequestHandler = async ({ request, params }) => {
	const [resource, username, extra] = params.path.split('/');
	if (extra !== undefined || username === '' || username === '.' || username === '..') error(404);

	const route = username ? resource + '/:username' : resource;
	if (!Object.hasOwn(routes, route)) error(404);
	if (!routes[route].includes(request.method)) error(405);

	const path = '/api/' + resource + (username ? '/' + encodeURIComponent(username) : '');
	const authorization = request.headers.get('authorization');
	if (!authorization?.startsWith('Bearer ')) error(401);
	const body = request.method === 'POST' || request.method === 'PUT' ? await request.text() : undefined;
	if (body && body.length > 2048) error(413);
	const response = await fetch((env.BACKEND_URL || 'http://localhost:8080') + path, {
		method: request.method, headers: { authorization, 'content-type': 'application/json' },
		body, redirect: 'error', signal: AbortSignal.timeout(5500)
	});
	if (response.status === 204) return new Response(null, { status: 204 });
	return new Response(response.body, {
		status: response.status, headers: { 'content-type': 'application/json', 'cache-control': 'no-store' }
	});
};

export { forward as GET, forward as POST, forward as PUT, forward as DELETE };
