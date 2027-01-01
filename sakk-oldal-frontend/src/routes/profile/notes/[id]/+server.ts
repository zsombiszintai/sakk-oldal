import { backend, numericId } from '#lib/server/backend.js';
import type { RequestHandler } from './$types';

export const PUT: RequestHandler = ({ request, params }) => {
	return backend(request, `/api/notes/${numericId(params.id)}`, 8192);
};

export const DELETE: RequestHandler = ({ request, params }) => {
	return backend(request, `/api/notes/${numericId(params.id)}`);
};
