import { backend, usernameSegment } from '#lib/server/backend.js';
import type { RequestHandler } from './$types';

export const POST: RequestHandler = ({ request, params }) => {
	return backend(request, `/api/friendrequest/${usernameSegment(params.target)}`);
};

export const PUT: RequestHandler = ({ request, params }) => {
	return backend(request, `/api/friendrequest/${usernameSegment(params.target)}`);
};
