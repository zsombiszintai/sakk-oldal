import { backend, numericId } from '#lib/server/backend.js';
import type { RequestHandler } from './$types';

export const POST: RequestHandler = ({ request, params }) => {
	return backend(request, `/api/favourites/${numericId(params.id)}`);
};

export const DELETE: RequestHandler = ({ request, params }) => {
	return backend(request, `/api/favourites/${numericId(params.id)}`);
};
