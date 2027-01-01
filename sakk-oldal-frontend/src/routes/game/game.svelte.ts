import { Chess, type Move, type Square, type Color, type PieceSymbol } from 'chess.js';
import { onMount, tick } from 'svelte';
import { auth } from '#lib/auth.svelte.js';
import { refreshProfile, type Category } from '../profile/profile.svelte.js';
import { invalidMove } from './invalidMove';
import { material } from './material';
import { premoveTargets, previewMoves, type Premove } from './premove';

export const files = 'abcdefgh';
type Game = {
	ratings:{w:number;b:number;category:Category}; rated:boolean;
	id: string; color: Color; opponent: string; fen: string;
	time: Record<Color, number>; lastMove: string; moves: string[]; result: string;
};

export function createGame() {
	let game = $state<Game>();
	const count = $derived(game?.moves.length ?? 0);
	let review = $state<number>();
	const ply = $derived(review ?? count);
	const replay = new Chess();
	const positions = [{ fen: replay.fen(), lastMove: '' }];

	function seek(index: number) {
		if (!game || busy || index < 0 || index > count) return;
		cancelPremoves();
		if (index === count) {
			review = undefined;
			return;
		}
		while (positions.length <= index) {
			const move = replay.move(game.moves[positions.length - 1]);
			positions.push({ fen: move.after, lastMove: move.lan });
		}
		review = index;
	}

	function navigate(event: KeyboardEvent) {
		if (!game || event.altKey || event.ctrlKey || event.metaKey ||
			document.querySelector('dialog[open]') || promote) return;
		switch (event.key) {
			case 'ArrowLeft': seek(ply - 1); break;
			case 'ArrowRight': seek(ply + 1); break;
			case 'Home': seek(0); break;
			case 'End': seek(count); break;
			case 'Escape': cancelPremoves(); return;
			default: return;
		}
		event.preventDefault();
	}

	let ready = $state(false);
	let selected = $state('5+0');
	let waiting = $state(false);
	let code = $state('');
	let invite = $state('');
	let busy = $state(false);
	let message = $state('');
	let offline = $state(false);
	let from = $state<Square>();
	let promote = $state<Square>();
	let premoves = $state<Premove[]>([]);
	const highlighted = $derived(new Set(premoves.flatMap(move => [move.from, move.to])));
	function clearSelection() {
		from = promote = gesture = drag = undefined;
	}
	function cancelPremoves() {
		premoves = [];
		if (!busy) clearSelection();
	}
	let elapsed = $state(0);
	let synced = 0;
	let sequence = 0;
	const fen = $derived(game?.fen);

	let pending = $state.raw<Move>();
	const board = $derived(new Chess(pending?.after ?? fen));
	const shown = $derived(review === undefined ? board : new Chess(positions[review].fen));
	const score = $derived.by(() => {
		const history = game?.moves.slice(0, ply) ?? [];
		if (pending) history.push(pending.san);
		return material(shown, history);
	});
	const lastMove = $derived(review === undefined ? pending?.lan ?? game?.lastMove : positions[review].lastMove);
	let gesture: { id:number; start:Square; fen:string; x:number; y:number } | undefined;
	let drag = $state<{x:number;y:number;piece:PieceSymbol;white:boolean;size:number}>();
	const black = $derived(game?.color === 'b');
	const mine = $derived(game && !game.result && board.turn() === game.color);
	const preview = $derived(review !== undefined || mine || !premoves.length ? shown : previewMoves(board, premoves));
	const squares = $derived(preview.board().flat().map((piece,i) => ({
		row: Math.floor(i/8), column: i%8, coordinate: (files[i%8]+(8-Math.floor(i/8))) as Square,
		piece: piece && piece.type, white: piece?.color === 'w'
	})));
	const playable = $derived(review === undefined && game && !game.result && !busy);
	const legalMoves = $derived(from && mine ? board.moves({ square: from, verbose: true }) : []);
	const moves = $derived(!from ? [] : mine ? legalMoves
		: premoveTargets(preview, from).map(to => ({
			to, promotion: preview.get(from!)?.type === 'p' && (to[1] === '1' || to[1] === '8')
		})));

	function submitMove(to: Square, promotion = 'q') {
		if (!from) return;
		if (mine) {
			const move = legalMoves.find(m => m.to === to && (!m.promotion || m.promotion === promotion));
			if (move) void send('move', move);
		} else {
			premoves.push({ from, to, promotion });
			from = promote = undefined;
		}
	}

	function clock(color: Color) {
		const ms = game ? game.time[color] - (!game.result && board.turn() === color ? elapsed : 0)
			: parseInt(selected)*60000;
		const seconds = Math.max(0, Math.ceil(ms/1000));
		return Math.floor(seconds/60) + ':' + String(seconds%60).padStart(2,'0');
	}

	let polling = false;
	async function send(action = 'state', move?: Move) {
		if (busy || (polling && action === 'state')) return;
		const version = ++sequence;
		if (action === 'state') polling = true;
		else { busy = true; message = ''; }
		if (move) {
			pending = move;
			clearSelection();
		}
		try {
			const token = await auth.getAccessToken();
			if (!token) {
				premoves = [];
				return;
			}
			if (version !== sequence) return;
			const response = await fetch('/game', {
				method:'POST', signal: AbortSignal.timeout(6000),
				headers: { Authorization: 'Bearer ' + token, 'Content-Type':'application/json' },
				body: JSON.stringify({ action, control:selected, code:invite.trim().toUpperCase(),
					id:game?.id, ply:game?.moves.length,
					from:move?.from, to:move?.to, promotion:move?.promotion ?? 'q' })
			});
			if (!response.ok) throw Error();
			const data = await response.json();
			if (version !== sequence) return;
			offline = false;
			if (move && data.error && data.game?.fen === game?.fen) {
				pending = undefined;
				void tick().then(() => invalidMove(move.from));
			} else if (data.error) message = data.error;
			const previous = game;
			if (data.game?.id !== game?.id) {
				review = undefined;
				replay.reset();
				positions.length = 1;
			}
			if (data.game?.id !== game?.id || data.game?.fen !== game?.fen || data.game?.result) {
				clearSelection();
				message = data.error || '';
			}
			if (data.error || data.game?.result || data.game?.id !== game?.id ||
				(action === 'move' && data.game?.moves.length !== (game?.moves.length ?? 0) + 1)) {
				premoves = [];
			}
			if (data.game?.result && !game?.result) void refreshProfile();
			game = data.game;
			waiting = !!data.waiting;
			code = data.code || '';
			if (data.control) selected = data.control;
			synced = performance.now();
			elapsed = 0;
			if (premoves.length && action === 'state' && game && previous && mine) {
				const queued = premoves.shift()!;
				const legal = board.moves({ square: queued.from, verbose: true })
					.find(m => m.to === queued.to && (!m.promotion || m.promotion === queued.promotion));
				if (legal && game.moves.length === previous.moves.length + 1) {
					void send('move', legal);
				} else cancelPremoves();
			}
		} catch {
			if (version === sequence) {
				offline = true;
				premoves = [];
				if (action === 'move') message = 'A lépést nem sikerült megerősíteni. Ellenőrizd az állást, majd próbáld újra.';
			}
		} finally {
			if (action === 'state') polling = false;
			else {
				pending = undefined;
				busy = false;
			}
		}
	}
	function startGesture(e: PointerEvent, start: Square) {
		if (!playable || promote || !e.isPrimary || e.button !== 0 || !fen) return;
		(e.currentTarget as HTMLElement).setPointerCapture(e.pointerId);
		gesture = { id:e.pointerId, start, fen, x:e.clientX, y:e.clientY };
	}

	function moveGesture(e: PointerEvent) {
		if (!gesture || gesture.id !== e.pointerId || gesture.fen !== fen) return;
		const piece = preview.get(gesture.start);
		if (!piece || piece.color !== game?.color) return;
		if (!drag && Math.hypot(e.clientX-gesture.x,e.clientY-gesture.y) < 7) return;
		from = gesture.start;
		drag = { x:e.clientX,y:e.clientY, piece:piece.type, white:piece.color==='w',
			size:(e.currentTarget as HTMLElement).offsetWidth };
	}

	function endGesture(e: PointerEvent) {
		if (!gesture || gesture.id !== e.pointerId) return;
		const target = document.elementFromPoint(e.clientX,e.clientY)?.closest<HTMLElement>('[data-square]')?.dataset.square as Square | undefined;
		const {start, fen:initial} = gesture;
		const moved = !!drag;
		gesture = drag = undefined;
		if (!target || initial !== fen || (moved && target === start)) return;
		if (start !== target && preview.get(start)?.color === game?.color) from = start;
		clickSquare(target, moved);
	}

	function rejectMove(square: Square) {
		invalidMove(square);
		if (premoves.length) cancelPremoves();
	}

	function clickSquare(to: Square, dragged = false) {
		if (!playable || promote) return;
		message = '';
		const move = moves.find(m => m.to === to);
		if (move?.promotion) promote = to;
		else if (move) submitMove(to);
		else if (from === to) from = undefined;
		else if (!dragged && preview.get(to)?.color === game?.color) {
			from = to;
			if (!moves.length) rejectMove(to);
		} else if (from) {
			rejectMove(from);
		}
	}

	const pollDelay = $derived.by(() => {
		if (!game || game.result || mine || offline) return 800;
		const minutes = parseInt(selected, 10);
		return minutes <= 1 ? 200 : minutes <= 3 ? 400 : minutes <= 5 ? 600 : 800;
	});
	$effect(() => {
		const poll = setInterval(() => {
			if (auth.authenticated && (offline || waiting || game && !game.result)) void send();
		}, pollDelay);
		return () => clearInterval(poll);
	});

	let funMode = $state(false);
	onMount(() => {
		funMode = localStorage.getItem('funMode') === 'on';
		ready = true;
		void send();
		const timer = setInterval(() => { elapsed = performance.now()-synced; }, 100);
		return () => { sequence++; clearInterval(timer); };
	});

	return {
		send, clock, seek, navigate, cancelPremoves, clearSelection, submitMove,
		startGesture, moveGesture, endGesture, clickSquare,
		cancelGesture() { gesture = drag = undefined; },
		set selected(value: string) { selected = value; },
		set invite(value: string) { invite = value; },
		get game() { return game; },
		get count() { return count; },
		get ply() { return ply; },
		get ready() { return ready; },
		get waiting() { return waiting; },
		get code() { return code; },
		get busy() { return busy; },
		get message() { return message; },
		get offline() { return offline; },
		get from() { return from; },
		get promote() { return promote; },
		get premoves() { return premoves; },
		get highlighted() { return highlighted; },
		get drag() { return drag; },
		get black() { return black; },
		get mine() { return mine; },
		get squares() { return squares; },
		get playable() { return playable; },
		get moves() { return moves; },
		get lastMove() { return lastMove; },
		get shown() { return shown; },
		get score() { return score; },
		get funMode() { return funMode; },
		get selected() { return selected; },
		get invite() { return invite; },
	};
}
