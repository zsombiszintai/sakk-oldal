import { Chess, SQUARES, type PieceSymbol, type Square } from 'chess.js';

export type Premove = { from: Square; to: Square; promotion: string };

// Project only our own moves. The actual position is checked before each submission.
export function previewMoves(board: Chess, queue: Premove[]) {
	const preview = new Chess(board.fen());
	for (const { from, to, promotion } of queue) {
		const piece = preview.get(from);
		if (!piece || piece.color === board.turn()) break;
		preview.remove(from);
		if (piece.type === 'k' && Math.abs(from.charCodeAt(0) - to.charCodeAt(0)) === 2) {
			const short = to[0] === 'g';
			const rook = preview.remove(((short ? 'h' : 'a') + from[1]) as Square);
			if (rook) preview.put(rook, ((short ? 'f' : 'd') + from[1]) as Square);
		}
		if (piece.type === 'p' && (to[1] === '1' || to[1] === '8')) {
			piece.type = promotion as PieceSymbol;
		}
		preview.put(piece, to);
	}
	return preview;
}

export function premoveTargets(board: Chess, from: Square) {
	const piece = board.get(from);
	if (!piece) return [];
	const file = from.charCodeAt(0);
	const rank = Number(from[1]);
	const white = piece.color === 'w';
	return SQUARES.filter(to => {
		if (board.get(to)?.color === piece.color) return false;
		const dx = to.charCodeAt(0) - file;
		const dy = Number(to[1]) - rank;
		const x = Math.abs(dx), y = Math.abs(dy);
		switch (piece.type) {
			case 'n': return x * y === 2;
			case 'p': {
				const forward = white ? 1 : -1;
				if (dy === forward) return x <= 1;
				if (x || rank !== (white ? 2 : 7) || dy !== 2 * forward) return false;
				break;
			}
			case 'k': {
				if (Math.max(x, y) === 1) return true;
				const rights = board.getCastlingRights(piece.color);
				if (y || x !== 2 || !(dx > 0 ? rights.k : rights.q)) return false;
				if (dx < 0 && board.get(white ? 'b1' : 'b8')?.color === piece.color) return false;
				break;
			}
			case 'b': if (x !== y) return false; break;
			case 'r': if (x && y) return false; break;
			case 'q': if (x && y && x !== y) return false; break;
		}
		for (let i = 1; i < Math.max(x, y); i++) {
			const square = String.fromCharCode(file + i * Math.sign(dx)) + (rank + i * Math.sign(dy));
			if (board.get(square as Square)?.color === piece.color) return false;
		}
		return true;
	});
}
