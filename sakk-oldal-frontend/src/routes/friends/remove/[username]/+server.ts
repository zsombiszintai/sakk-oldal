import { backend, usernameSegment } from '#lib/server/backend.js';
import type { RequestHandler } from './$types';

export const DELETE: RequestHandler = ({ request, params }) => {
	return backend(request, `/api/friends/${usernameSegment(params.username)}`);
};
