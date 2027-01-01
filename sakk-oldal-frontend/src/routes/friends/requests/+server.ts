import { backend } from '#lib/server/backend.js';
import type { RequestHandler } from './$types';

export const GET: RequestHandler = ({ request }) => {
	return backend(request, '/api/friendrequest');
};
