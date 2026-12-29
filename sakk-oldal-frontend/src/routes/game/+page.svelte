<script lang="ts">
	import './game.css';
	import { profile, refreshProfile, category, categories, type Category } from '#lib/profile.svelte.js';
	import Piece from './Piece.svelte';
	import { invalidMove } from './invalidMove';
	import { premoveTargets } from './premove';
	import { onMount, tick } from 'svelte';
	import { auth } from '#lib/auth.svelte.js';

	const durations = [1, 3, 5, 10];
	const increments = [0, 2, 5];
	const files = 'abcdefgh';
	import { Chess, type Square, type Color, type PieceSymbol } from 'chess.js';
	type Game = {
		ratings:{w:number;b:number;category:Category}; rated:boolean;
		id: string; color: Color; opponent: string; fen: string;
		time: Record<Color, number>; lastMove: string; moves: string[]; result: string;
	};
	const names = { k:'király', q:'vezér', b:'futó', n:'huszár', r:'bástya', p:'gyalog' };
	let game = $state<Game>();
	let drawer = $state<HTMLDialogElement>();
	const count = $derived(game?.moves.length ?? 0);
	$effect(() => {
		if (!count) return;
		void tick().then(scrollHistory);
	});
	function scrollHistory() {
		for (const list of document.querySelectorAll('.move-list')) list.scrollTop = list.scrollHeight;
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
	let premove = $state<{ from: Square; to: Square; promotion: string }>();
	function cancelPremove() {
		premove = from = promote = gesture = drag = undefined;
	}
	let elapsed = $state(0);
	let synced = 0;
	let sequence = 0;
	const fen = $derived(game?.fen);
	const board = $derived(new Chess(fen));
	const promotions = { q:'Vezér', r:'Bástya', b:'Futó', n:'Huszár' } as const;
	let gesture: { id:number; start:Square; fen:string; x:number; y:number } | undefined;
	let drag = $state<{x:number;y:number;piece:PieceSymbol;white:boolean;size:number}>();
	const black = $derived(game?.color === 'b');
	const mine = $derived(game && !game.result && board.turn() === game.color);
	const squares = $derived(board.board().flat().map((piece,i) => ({
		row: Math.floor(i/8), column: i%8, coordinate: (files[i%8]+(8-Math.floor(i/8))) as Square,
		piece: piece && piece.type, white: piece?.color === 'w'
	})));
	const playable = $derived(game && !game.result && !busy);
	const moves = $derived(!from ? [] : mine ? board.moves({ square: from, verbose: true })
		: premoveTargets(board, from).map(to => ({
			to, promotion: board.get(from!)?.type === 'p' && (to[1] === '1' || to[1] === '8')
		})));

	function submitMove(to: Square, promotion = 'q') {
		if (!from) return;
		if (mine) void send('move', to, promotion);
		else {
			premove = { from, to, promotion };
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
	async function send(action = 'state', to?: Square, promotion = 'q') {
		if (busy || (polling && action === 'state')) return;
		const version = ++sequence;
		if (action === 'state') polling = true;
		else { busy = true; message = ''; }
		try {
			const token = await auth.getAccessToken();
			if (!token) return;
			if (version !== sequence) return;
			const response = await fetch('/api/game', {
				method:'POST', signal: AbortSignal.timeout(6000),
				headers: { Authorization: 'Bearer ' + token, 'Content-Type':'application/json' },
				body: JSON.stringify({ action, control:selected, code:invite.trim().toUpperCase(),
					id:game?.id, ply:game?.moves.length, from, to, promotion })
			});
			if (!response.ok) throw Error();
			const data = await response.json();
			if (version !== sequence) return;
			offline = false;
			if (action === 'move' && data.error && from && data.game?.fen === game?.fen) {
				promote = undefined;
				invalidMove(from);
			} else if (data.error) message = data.error;
			const queued = premove;
			const previous = game;
			if (data.game?.id !== game?.id || data.game?.fen !== game?.fen || data.game?.result) {
				cancelPremove();
				message = data.error || '';
			}
			if (data.game?.result && !game?.result) void refreshProfile();
			game = data.game;
			waiting = !!data.waiting;
			code = data.code || '';
			if (data.control) selected = data.control;
			synced = performance.now();
			elapsed = 0;
			if (queued && action === 'state' && game && previous && game.id === previous.id &&
				!game.result && mine && game.moves.length === previous.moves.length + 1) {
				premove = undefined;
				const legal = board.moves({ square: queued.from, verbose: true })
					.some(m => m.to === queued.to && (!m.promotion || m.promotion === queued.promotion));
				if (legal) {
					from = queued.from;
					void send('move', queued.to, queued.promotion);
				}
			}
		} catch {
			if (version === sequence) {
				offline = true;
				if (action === 'move') message = 'A lépést nem sikerült megerősíteni. Ellenőrizd az állást, majd próbáld újra.';
			}
		} finally {
			if (action === 'state') polling = false;
			else busy = false;
		}
	}
	function startGesture(e: PointerEvent, start: Square) {
		if (!playable || promote || !e.isPrimary || e.button !== 0 || !fen) return;
		(e.currentTarget as HTMLElement).setPointerCapture(e.pointerId);
		gesture = { id:e.pointerId, start, fen, x:e.clientX, y:e.clientY };
	}

	function moveGesture(e: PointerEvent) {
		if (!gesture || gesture.id !== e.pointerId || gesture.fen !== fen) return;
		const piece = board.get(gesture.start);
		if (!piece || piece.color !== game?.color) return;
		if (!drag && Math.hypot(e.clientX-gesture.x,e.clientY-gesture.y) < 7) return;
		premove = undefined;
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
		if (start !== target && board.get(start)?.color === game?.color) from = start;
		clickSquare(target, moved);
	}

	function clickSquare(to: Square, dragged = false) {
		if (!playable || promote) return;
		premove = undefined;
		message = '';
		const move = moves.find(m => m.to === to);
		if (move?.promotion) promote = to;
		else if (move) submitMove(to);
		else if (from === to) from = undefined;
		else if (!dragged && board.get(to)?.color === game?.color) {
			from = to;
			if (!moves.length) invalidMove(to);
		} else if (from) {
			invalidMove(from);
		}
	}

	let funMode = $state(false);
	onMount(() => {
		funMode = localStorage.getItem('funMode') === 'on';
		ready = true;
		void send();
		const poll = setInterval(() => {
			if (auth.authenticated && (offline || waiting || game && !game.result)) void send();
		}, 800);
		const timer = setInterval(() => { elapsed = performance.now()-synced; }, 100);
		return () => { clearInterval(poll); clearInterval(timer); };
	});
</script>

<svelte:window onkeydown={e => { if (e.key === 'Escape' && premove) cancelPremove(); }} />

<svelte:head>
	<title>Játék indítása · Sakk</title>
	<meta name="description" content="Válassz időbeosztást, és készülj a következő sakkpartidra." />
</svelte:head>

{#snippet history()}
	<div class="move-heading"><span>#</span><span>Világos</span><span>Sötét</span></div>
	<div class="move-list">
		{#each Array(Math.ceil(count/2)) as _, i}
			<div class="pair">
				<span>{i+1}.</span>
				<span class:latest={count === i*2+1}>{game?.moves[i*2]}</span>
				<span class:latest={count === i*2+2}>{game?.moves[i*2+1] ?? ''}</span>
			</div>
		{:else}
			<p>Még nincs lépés.</p>
		{/each}
	</div>
{/snippet}

<main class:playing={!!game} class="game-page mx-auto grid max-w-[1440px] grid-cols-[minmax(0,1fr)_272px] items-start gap-9 p-8 max-[1100px]:grid-cols-[minmax(0,1fr)_230px] max-[1100px]:gap-5 max-[1100px]:p-6 max-[850px]:grid-cols-1 max-[850px]:p-5 max-[480px]:p-3">
	<section class="panel mt-[58px] rounded-xl border border-solid border-panel-border bg-panel px-5 pt-6 pb-[18px] max-[1100px]:px-[14px] max-[850px]:mt-0" aria-label="Parti">
		{#if game}
			<div class="desktop-history">
				<h1 id="game-title">Lépések <small>{game.rated ? categories[category(selected)] : 'Privát'} · {selected}</small></h1>
				{@render history()}
			</div>
			<button class="action secondary history-toggle" onclick={() => {drawer?.showModal(); scrollHistory()}}>
				Lépések {count ? '· '+count : ''}
			</button>
			<dialog bind:this={drawer} aria-label="Lépések">
				<header>Lépések · {selected}<button aria-label="Bezárás" onclick={() => drawer?.close()}>×</button></header>
				{@render history()}
			</dialog>
			{#if game.result}<strong class="result" role="status">{game.result}</strong>{/if}
			{#if game.result}
				<button class="action" disabled={busy} onclick={() => send('leave')}>Új parti</button>
			{:else}
				<button class="action secondary" disabled={busy} onclick={() => confirm('Feladod a partit?') && send('resign')}>Feladás</button>
			{/if}
		{:else if waiting}
			<h1 id="game-title">{code ? 'Várakozás barátra' : 'Ellenfél keresése…'}</h1>
			<p>{selected}</p>
			{#if code}<p>Küldd el ezt a kódot a másik játékosnak.</p><strong class="select-all font-mono text-2xl tracking-wider">{code}</strong>{/if}
			<button class="action secondary" disabled={busy} onclick={() => send('cancel')}>Mégse</button>
		{:else}
		<h1 id="game-title">Játék indítása</h1>
		<fieldset class="m-0 min-w-0 border-0 p-0" aria-label="Time control">
			<div class="mt-[18px] grid gap-4 max-[850px]:grid-cols-2 max-[480px]:grid-cols-1">
				{#each durations as duration}
					<div class="min-w-0">
						<h2 class="mt-0 mb-[7px] text-[11px] font-normal text-stone-400">{duration} perc</h2>
						<div class="grid grid-cols-3 gap-1.5">
							{#each increments as bonus}
								<label class="relative flex cursor-pointer items-center justify-center rounded-md border border-solid border-panel-border bg-surface px-1 py-[13px] text-[15px] font-semibold whitespace-nowrap tabular-nums hover:border-wood has-checked:border-sand has-checked:bg-wood/30 has-checked:text-orange-200 has-checked:inset-ring has-checked:inset-ring-sand">
									<input class="sr-only" type="radio" name="time-control" value={duration + '+' + bonus} bind:group={selected} aria-label={duration + ' perc, ' + bonus + ' másodperc lépésenkénti időbónusz'} />
									<span>{duration}<span class="font-normal text-stone-400"> + </span>{bonus}</span>
								</label>
							{/each}
						</div>
					</div>
				{/each}
			</div>
			<p class="mt-3 mb-0 text-[10px] leading-relaxed text-stone-400">{categories[category(selected)]} · Az ellenfélkeresés értékelt, a privát parti barátságos.</p>
		</fieldset>
		{#if ready && auth.authenticated}
			<button class="action" disabled={busy} onclick={() => send('find')}>Ellenfél keresése</button>
			<button class="action secondary" disabled={busy} onclick={() => send('host')}>Privát szoba létrehozása</button>
			<form class="mt-4 flex gap-1" onsubmit={e => { e.preventDefault(); void send('join'); }}>
				<input class="min-w-0 w-full rounded-md bg-surface px-2 text-sm" aria-label="Szobakód" placeholder="Szobakód" maxlength="10" bind:value={invite} />
				<button class="rounded-md bg-wood p-2 text-sm" disabled={busy || invite.trim().length !== 10}>Belépés</button>
			</form>
		{:else}
			<button class="action" disabled={!ready || auth.loading} onclick={auth.login}>Bejelentkezés a játékhoz</button>
		{/if}
		{/if}
		{#if offline || message || (ready && auth.error)}
			<p role="alert">{offline ? 'Kapcsolódási hiba. Újrapróbálkozás…' : message || auth.error}</p>
		{/if}
	</section>

	<section class="table-area order-first min-w-0 w-full max-w-[min(760px,calc(100svh-180px))] justify-self-center max-[1100px]:max-w-[760px]">
		<div class:running={game && !game.result && !mine} class="player mb-[14px] flex min-h-11 items-center gap-3 max-[480px]:gap-2">
			<img class="size-11 shrink-0 rounded-full [clip-path:circle(41%)] scale-[1.2] border-0 bg-transparent object-cover shadow-none outline-none ring-0 max-[480px]:size-8" src="/images/default-avatar.png" alt="Opponent avatar" width="44" height="44" />
			<div class="flex min-w-0 flex-col gap-1.5 [&>strong]:text-sm [&>strong]:font-semibold [&>strong]:[overflow-wrap:anywhere] [&>span]:flex [&>span]:items-center [&>span]:gap-[5px] [&>span]:text-[11px] [&>span]:text-stone-400"><strong>{game?.opponent || 'Ellenfél'}{#if game?.ratings}&nbsp;({game.ratings[black?'w':'b']}){/if}</strong></div>
			<span class="ml-auto rounded-[5px] bg-surface px-[18px] py-2.5 text-[25px] font-semibold text-stone-400 tabular-nums max-[480px]:px-2 max-[480px]:text-[19px]">{clock(black ? 'w':'b')}</span>
		</div>
		<div class="board grid aspect-square grid-cols-8 overflow-hidden rounded-[5px] shadow-xl [container-type:inline-size]" role="group" aria-label="Sakktábla">
			{#each black ? [...squares].reverse() : squares as square, i}
				<button aria-label={square.coordinate + ' ' + (square.piece ? (square.white ? 'világos ' : 'sötét ') + names[square.piece] : '')} disabled={!playable}
					oncontextmenu={e => { if (premove) { e.preventDefault(); cancelPremove(); } }}
					data-square={square.coordinate}
					onpointerdown={e => startGesture(e,square.coordinate)}
					onpointermove={moveGesture} onpointerup={endGesture}
					onpointercancel={() => { gesture = drag = undefined; }}
					onclick={e => { if (!e.detail) clickSquare(square.coordinate); }}
					class:last={game?.lastMove?.slice(0,2) === square.coordinate || game?.lastMove?.slice(2,4) === square.coordinate}
					class:queued={premove?.from === square.coordinate || premove?.to === square.coordinate}
					class:chosen={from === square.coordinate}
					class:danger={square.piece === 'k' && square.white === (board.turn()==='w') && board.inCheck()}
					class={['border-0 p-0 enabled:cursor-pointer relative flex aspect-square items-center justify-center', (square.row + square.column) % 2 === 1 ? 'bg-wood text-cream' : 'bg-cream text-wood']}>
					{#if moves.some(m => m.to === square.coordinate)}<span class="target" class:capture={!!square.piece}></span>{/if}
					{#if i%8 === 0}<span class="absolute top-[5px] left-1 z-10 text-[clamp(8px,1.6cqi,12px)] leading-none font-semibold" aria-hidden="true">{8 - square.row}</span>{/if}
					{#if i >= 56}<span class="absolute right-1 bottom-[3px] z-10 text-[clamp(8px,1.6cqi,12px)] leading-none font-semibold" aria-hidden="true">{files[square.column]}</span>{/if}
					{#if square.piece}
						<span class="figure" class:dragging={drag && from === square.coordinate}><Piece piece={square.piece} white={square.white}/></span>
					{/if}
				</button>
			{/each}
			{#if funMode}
				<img data-fun-mode src="/images/fun-mode.jpg" alt=""
					class="pointer-events-none absolute inset-0 z-30 m-auto w-2/5 rounded-xl opacity-0 shadow-2xl" />
			{/if}
			{#if promote}
				<div class="promotion">
					<div>
						<strong>Gyalogátváltozás</strong>
						{#each Object.entries(promotions) as [key, name]}
							<button disabled={busy} onclick={() => promote && submitMove(promote, key)}>
								<span><Piece piece={key as keyof typeof promotions} white={!black}/></span>{name}
							</button>
						{/each}
						<button disabled={busy} onclick={() => promote = undefined}>Mégse</button>
					</div>
				</div>
			{/if}
		</div>
		<div class:running={!!mine} class="player mt-[14px] flex min-h-11 items-center gap-3 max-[480px]:gap-2">
			<img class="size-11 shrink-0 rounded-full [clip-path:circle(41%)] scale-[1.2] border-0 bg-transparent object-cover shadow-none outline-none ring-0 max-[480px]:size-8" src="/images/default-avatar.png" alt="Saját profilkép" width="44" height="44" />
			<div class="flex min-w-0 flex-col gap-1.5 [&>strong]:text-sm [&>strong]:font-semibold [&>strong]:[overflow-wrap:anywhere] [&>span]:flex [&>span]:items-center [&>span]:gap-[5px] [&>span]:text-[11px] [&>span]:text-stone-400"><strong>{#if ready && auth.username}<a href="/profile">{auth.username}{#if game?.ratings || profile.data}&nbsp;({game?.ratings?.[black?'b':'w'] ?? profile.data?.ratings[category(selected)]}){/if}</a>{:else}Vendég{/if}</strong></div>
			<span class="ml-auto rounded-[5px] bg-stone-200 px-[18px] py-2.5 text-[25px] font-semibold text-stone-800 tabular-nums max-[480px]:px-2 max-[480px]:text-[19px]" aria-label="Saját idő">{clock(black ? 'b':'w')}</span>
		</div>
	</section>
	{#if drag}
		<span class="ghost" style:left={drag.x+'px'} style:top={drag.y+'px'} style:width={drag.size+'px'}><Piece piece={drag.piece} white={drag.white}/></span>
	{/if}
</main>
<style>
	@media(max-width:850px), (max-height:540px) and (orientation:landscape) {
		main { display:block; padding:16px 12px; max-width:min(100%,760px) }
		.panel { margin:0; padding:18px 14px; min-width:0 }
		main:not(.playing) { max-width:540px }
		main:not(.playing) .table-area { display:none }
		fieldset > div { grid-template-columns:1fr; gap:9px }
		h2 { display:none }
		label, form button { min-height:44px }
		input { font-size:16px }
		.playing { padding:0 6px 12px; display:flex; flex-direction:column; gap:0; align-items:center }
		.table-area { max-width:min(100%,calc(100svh - 166px)) }
		.player { min-height:46px; margin:0; padding:0 4px }
		.player img { width:30px; height:30px }
		.player strong { overflow:hidden; text-overflow:ellipsis; white-space:nowrap }
		.player > span { padding:4px 12px; font-size:20px }
		.playing .panel { display:grid; grid-template-columns:1fr auto; align-items:center; gap:4px 8px; padding:10px 12px; width:100%; order:1 }
		.playing .action { margin:0; font-size:14px }
		.playing .panel { grid-template-columns:1fr 1fr; background:none; border:none; padding:6px 0 }
		.playing .result, [role=alert] { grid-column:1/-1; margin:4px 0; order:3 }
		.desktop-history { display:none }
		.history-toggle { display:block }
	}
	@media(max-height:540px) and (orientation:landscape) {
		.playing { display:grid; grid-template-columns:minmax(0,1fr) minmax(190px,32%); gap:12px; max-width:none; padding:0 8px }
		.table-area { max-width:min(100%,calc(100svh - 150px)) }
		.playing .panel { display:block; margin:0; padding:12px }
		.playing .action { margin-top:10px }
	}
	.player a { color:inherit; text-decoration:none }
	.player a:hover { text-decoration:underline }
</style>

