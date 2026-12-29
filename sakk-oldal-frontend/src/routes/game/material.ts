import type { Chess, Color, PieceSymbol } from 'chess.js';

const values = { p: 1, n: 3, b: 3, r: 5, q: 9, k: 0 };
const order: PieceSymbol[] = ['p', 'n', 'b', 'r', 'q'];

export function material(board: Chess, moves: string[]) {
	const initial = { p: 8, n: 2, b: 2, r: 2, q: 1, k: 1 };
	const missing = { w: { ...initial }, b: { ...initial } };

	moves.forEach((san, ply) => {
		const promotion = san.match(/=([QRBN])/)?.[1];
		if (!promotion) return;
		const pieces = missing[ply % 2 === 0 ? 'w' : 'b'];
		pieces.p--;
		pieces[promotion.toLowerCase() as PieceSymbol]++;
	});

	let balance = 0;
	for (const piece of board.board().flat()) {
		if (!piece) continue;
		missing[piece.color][piece.type]--;
		balance += piece.color === 'w' ? values[piece.type] : -values[piece.type];
	}

	function captured(color: Color) {
		return order.flatMap(type => Array<PieceSymbol>(missing[color][type]).fill(type));
	}
	return {
		w: { pieces: captured('b'), lead: Math.max(0, balance) },
		b: { pieces: captured('w'), lead: Math.max(0, -balance) }
	};
}
