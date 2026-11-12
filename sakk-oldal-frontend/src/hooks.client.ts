import { auth } from '#lib/auth.svelte.js';
import type { ClientInit } from '@sveltejs/kit/hooks';

export const init: ClientInit = () => {
	// Authentication must not delay hydration and the sidebar's event handlers.
	void auth.initialize();
};
