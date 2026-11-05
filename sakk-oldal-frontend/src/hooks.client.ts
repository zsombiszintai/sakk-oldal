import { auth } from '#lib/auth.svelte.js';
import type { ClientInit } from '@sveltejs/kit/hooks';

export const init: ClientInit = async () => {
	await auth.initialize();
};
