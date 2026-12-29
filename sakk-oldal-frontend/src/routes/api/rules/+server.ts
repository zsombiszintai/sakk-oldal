import { Chess } from 'chess.js';
import { json, error } from '@sveltejs/kit';

// Stateless position evaluation. Only Spring can save a move.
export async function POST({ request }: { request: Request }) {
	const body = await request.text();
	if (body.length > 512) error(413);
	try {
		const { fen, from, to, promotion } = JSON.parse(body);
		if (typeof fen !== 'string' || !/^[a-h][1-8]$/.test(from) ||
			!/^[a-h][1-8]$/.test(to) || !/^[qrbn]$/.test(promotion)) return json({ legal:false });
		const board = new Chess(fen);
		const move = board.move({ from, to, promotion });
		const reason = board.isCheckmate() ? 'CHECKMATE' :
			board.isStalemate() ? 'STALEMATE' :
			board.isInsufficientMaterial() ? 'INSUFFICIENT_MATERIAL' :
			board.isDrawByFiftyMoves() ? 'FIFTY_MOVE_RULE' : null;
		return json({ legal:true, fen:board.fen(), san:move.san, uci:move.lan, reason });
	} catch {
		return json({ legal:false });
	}
}
