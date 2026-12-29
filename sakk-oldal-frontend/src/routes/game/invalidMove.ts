import type { Square } from 'chess.js';

export function invalidMove(square: Square) {
	const piece = document.querySelector<SVGSVGElement>(`[data-square="${square}"] .figure svg`);
	if (!piece) return;

	const photo = document.querySelector<HTMLImageElement>('[data-fun-mode]');
	if (photo) {
		for (const animation of photo.getAnimations()) animation.cancel();
		photo.animate([{ opacity: 1 }, { opacity: 1 }], 1000);
	}

	for (const animation of piece.getAnimations()) {
		if (animation.id === 'invalid-move') animation.cancel();
	}
	const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
	const offsets = reduced ? [0, 0] : [0, -5, 5, -4, 3, -1, 0];
	piece.animate(offsets.map(x => ({
		transform: `translateX(${x}%)`,
		fill: '#f04444',
		stroke: '#861818'
	})), { id: 'invalid-move', duration: 150 });
}
