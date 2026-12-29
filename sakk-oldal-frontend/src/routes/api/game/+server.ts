import { forward } from '#lib/server/backend.js';
import type { RequestHandler } from './$types';

export const POST: RequestHandler = ({ request }) => forward(request, '/api/game');
