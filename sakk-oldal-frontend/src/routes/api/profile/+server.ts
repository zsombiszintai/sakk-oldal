import { forward } from '#lib/server/backend.js';
import type { RequestHandler } from './$types';

export const GET: RequestHandler = ({ request }) => forward(request, '/api/profile');
