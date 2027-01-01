import { backend } from '#lib/server/backend.js';
import type { RequestHandler } from './$types';

export const GET: RequestHandler = ({ request, url }) => {
	return backend(request, '/api/notes' + url.search);
};

export const POST: RequestHandler = ({ request, url }) => {
	return backend(request, '/api/notes' + url.search, 8192);
};
