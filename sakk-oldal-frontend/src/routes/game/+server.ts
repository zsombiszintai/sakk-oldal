import { backend } from '#lib/server/backend.js';
import type { RequestHandler } from './$types';

export const POST: RequestHandler = ({ request }) => {
	return backend(request, '/api/game');
};
