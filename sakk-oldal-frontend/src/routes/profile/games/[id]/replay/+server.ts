import { backend, numericId } from '#lib/server/backend.js';
import type { RequestHandler } from './$types';

export const GET: RequestHandler = ({ request, params }) => {
	return backend(request, `/api/games/${numericId(params.id)}/replay`);
};
