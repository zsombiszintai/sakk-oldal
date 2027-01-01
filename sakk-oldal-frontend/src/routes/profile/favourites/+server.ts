import { backend } from '#lib/server/backend.js';
import type { RequestHandler } from './$types';

export const GET: RequestHandler = ({ request, url }) => {
	return backend(request, '/api/favourites' + url.search);
};
