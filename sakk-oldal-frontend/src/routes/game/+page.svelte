<script lang="ts">
	import { profile, refreshProfile, category, categories, type Category } from '#lib/profile.svelte.js';
	import Piece from './Piece.svelte';
	import { invalidMove } from './invalidMove';
	import { onMount, tick } from 'svelte';
	import { auth } from '#lib/auth.svelte.js';

	const durations = [1, 3, 5, 10];
	const increments = [0, 2, 5];
	const files = 'abcdefgh';
	import { Chess, type Square, type Color, type PieceSymbol } from 'chess.js';
	type Game = {
		ratings:{w:number;b:number;category:Category}; rated:boolean;
		id: string; color: Color; opponent: string; fen: string;
		time: Record<Color, number>; moves: string[]; result: string;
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
	const moves = $derived(from ? board.moves({ square: from, verbose: true }) : []);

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
			if (data.game?.fen !== game?.fen || data.game?.result) {
				from = promote = undefined;
				message = data.error || '';
			}
			if (data.game?.result && !game?.result) void refreshProfile();
			game = data.game;
			waiting = !!data.waiting;
			code = data.code || '';
			if (data.control) selected = data.control;
			synced = performance.now();
			elapsed = 0;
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
		if (!mine || busy || promote || !e.isPrimary || e.button !== 0 || !fen) return;
		(e.currentTarget as HTMLElement).setPointerCapture(e.pointerId);
		gesture = { id:e.pointerId, start, fen, x:e.clientX, y:e.clientY };
	}

	function moveGesture(e: PointerEvent) {
		if (!gesture || gesture.id !== e.pointerId || gesture.fen !== fen) return;
		const piece = board.get(gesture.start);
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
		if (start !== target && board.get(start)?.color === game?.color) from = start;
		clickSquare(target, moved);
	}

	function clickSquare(to: Square, dragged = false) {
		if (!mine || busy || promote) return;
		message = '';
		const move = moves.find(m => m.to === to);
		if (move?.promotion) promote = to;
		else if (move) void send('move', to);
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

<main class:playing={!!game} class="mx-auto grid max-w-[1440px] grid-cols-[minmax(0,1fr)_272px] items-start gap-9 p-8 max-[1100px]:grid-cols-[minmax(0,1fr)_230px] max-[1100px]:gap-5 max-[1100px]:p-6 max-[850px]:grid-cols-1 max-[850px]:p-5 max-[480px]:p-3">
	<section class="panel mt-[58px] rounded-xl border border-solid border-[#2a302b] bg-[#181d19] px-5 pt-6 pb-[18px] max-[1100px]:px-[14px] max-[850px]:mt-0" aria-label="Parti">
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
						<h2 class="mt-0 mb-[7px] text-[11px] font-normal text-[#a2aca2]">{duration} perc</h2>
						<div class="grid grid-cols-3 gap-1.5">
							{#each increments as bonus}
								<label class="relative flex cursor-pointer items-center justify-center rounded-md border border-solid border-[#343b32] bg-[#222820] px-1 py-[13px] text-[15px] font-semibold whitespace-nowrap tabular-nums hover:border-[#8c694e] has-checked:border-[#b58a68] has-checked:bg-[#3c2f23] has-checked:text-[#e2bf9f] has-checked:shadow-[inset_0_0_0_1px_#b58a68]">
									<input class="sr-only" type="radio" name="time-control" value={duration + '+' + bonus} bind:group={selected} aria-label={duration + ' perc, ' + bonus + ' másodperc lépésenkénti időbónusz'} />
									<span>{duration}<span class="font-normal text-[#899588]"> + </span>{bonus}</span>
								</label>
							{/each}
						</div>
					</div>
				{/each}
			</div>
			<p class="mt-3 mb-0 text-[10px] leading-relaxed text-[#899588]">{categories[category(selected)]} · Az ellenfélkeresés értékelt, a privát parti barátságos.</p>
		</fieldset>
		{#if ready && auth.authenticated}
			<button class="action" disabled={busy} onclick={() => send('find')}>Ellenfél keresése</button>
			<button class="action secondary" disabled={busy} onclick={() => send('host')}>Privát szoba létrehozása</button>
			<form class="mt-4 flex gap-1" onsubmit={e => { e.preventDefault(); void send('join'); }}>
				<input class="min-w-0 w-full rounded-md bg-[#292f29] px-2 text-sm" aria-label="Szobakód" placeholder="Szobakód" maxlength="10" bind:value={invite} />
				<button class="rounded-md bg-[#73573f] p-2 text-sm" disabled={busy || invite.trim().length !== 10}>Belépés</button>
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
			<div class="flex min-w-0 flex-col gap-1.5 [&>strong]:text-sm [&>strong]:font-semibold [&>strong]:[overflow-wrap:anywhere] [&>span]:flex [&>span]:items-center [&>span]:gap-[5px] [&>span]:text-[11px] [&>span]:text-[#899588]"><strong>{game?.opponent || 'Ellenfél'}{#if game?.ratings}&nbsp;({game.ratings[black?'w':'b']}){/if}</strong></div>
			<span class="ml-auto rounded-[5px] bg-[#252b25] px-[18px] py-2.5 text-[25px] font-semibold text-[#899588] tabular-nums max-[480px]:px-2 max-[480px]:text-[19px]">{clock(black ? 'w':'b')}</span>
		</div>
		<div class="board grid aspect-square grid-cols-8 overflow-hidden rounded-[5px] shadow-[0_12px_32px_#0003] [container-type:inline-size]" role="group" aria-label="Sakktábla">
			{#each black ? [...squares].reverse() : squares as square, i}
				<button aria-label={square.coordinate + ' ' + (square.piece ? (square.white ? 'világos ' : 'sötét ') + names[square.piece] : '')} disabled={!mine || busy}
					data-square={square.coordinate}
					onpointerdown={e => startGesture(e,square.coordinate)}
					onpointermove={moveGesture} onpointerup={endGesture}
					onpointercancel={() => { gesture = drag = undefined; }}
					onclick={e => { if (!e.detail) clickSquare(square.coordinate); }}
					class:chosen={from === square.coordinate}
					class:danger={square.piece === 'k' && square.white === (board.turn()==='w') && board.inCheck()}
					class={['border-0 p-0 enabled:cursor-pointer relative flex aspect-square items-center justify-center', (square.row + square.column) % 2 === 1 ? 'bg-[#886247] text-[#e5d6bb]' : 'bg-[#e5d6bb] text-[#886247]']}>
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
							<button disabled={busy} onclick={() => send('move', promote, key)}>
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
			<div class="flex min-w-0 flex-col gap-1.5 [&>strong]:text-sm [&>strong]:font-semibold [&>strong]:[overflow-wrap:anywhere] [&>span]:flex [&>span]:items-center [&>span]:gap-[5px] [&>span]:text-[11px] [&>span]:text-[#899588]"><strong>{#if ready && auth.username}<a href="/profile">{auth.username}{#if game?.ratings || profile.data}&nbsp;({game?.ratings?.[black?'b':'w'] ?? profile.data?.ratings[category(selected)]}){/if}</a>{:else}Vendég{/if}</strong></div>
			<span class="ml-auto rounded-[5px] bg-[#e9e3d5] px-[18px] py-2.5 text-[25px] font-semibold text-[#332c24] tabular-nums max-[480px]:px-2 max-[480px]:text-[19px]" aria-label="Saját idő">{clock(black ? 'b':'w')}</span>
		</div>
	</section>
	{#if drag}
		<span class="ghost" style:left={drag.x+'px'} style:top={drag.y+'px'} style:width={drag.size+'px'}><Piece piece={drag.piece} white={drag.white}/></span>
	{/if}
</main>
<style>
	.action { width:100%; margin-top:12px; padding:12px; border:1px solid #977254; border-radius:7px; background:#825635; color:#fff5e9; font-weight:600; cursor:pointer }
	.secondary { background:#252b25 }
	.action:hover { border-color:#e2bf9f }
	.action:disabled { opacity:.6 }
	.board { position:relative; grid-template-rows:repeat(8,minmax(0,1fr)); user-select:none; -webkit-touch-callout:none }
	.board > button { touch-action:none; min-width:0; min-height:0; width:100%; height:100%; }
	.board > button span { pointer-events:none }
	.chosen { box-shadow:inset 0 0 0 100px #c2d54675 }
	.danger { background:radial-gradient(#fa8675,#ac4134) }
	.target { position:absolute; width:29%; aspect-ratio:1; border-radius:50%; background:#203b23a8 }
	.capture { width:95%; border:0.72cqi solid #324c2ac9; background:none }
	.ghost { position:fixed; z-index:50; transform:translate(-50%,-55%); pointer-events:none; aspect-ratio:1 }
	.promotion { position:absolute; inset:0; z-index:20; background:#101311a6; display:grid; place-items:center }
	.promotion div { width:min(94%,360px); padding:12px; border-radius:12px; background:#181d19; display:grid; grid-template-columns:repeat(4,1fr); gap:5px; text-align:center }
	.promotion strong, .promotion button:last-child { grid-column:1/-1 }
	.promotion button { border:0; padding:8px 0; min-height:42px; border-radius:6px; background:#33392f; color:#fff8e7; cursor:pointer }
	.promotion span { display:block; width:min(14cqi,52px); margin:auto }
	.playing .player > span { background:#252b25; color:#adbaad }
	.playing .running > span { background:#e9e3d5; color:#252b25; box-shadow:inset 4px 0 #91b36a }
	[role=alert] { color:#efbd8f; font-size:14px }
	.figure { position:absolute; inset:0 }
	.dragging { opacity:.25 }
	.history-toggle { display:none }
	h1, header { font-size:20px; font-weight:600; display:flex; align-items:center; justify-content:space-between; margin:0 }
	small { font-size:14px; color:#d5a77d }
	dialog { position:fixed; inset:0 0 0 auto; margin:0; padding:16px; height:100dvh; max-height:100dvh; width:min(86vw,340px); background:#181d19; color:#eceee9; border:none }
	dialog::backdrop { background:#090c09aa }
	header button { border:0; border-radius:8px; background:#303730; color:inherit; width:44px; height:44px; font-size:26px }
	.move-heading,.pair { display:grid; grid-template-columns:20% 40% 40%; align-items:center; font-variant-numeric:tabular-nums }
	.move-heading { color:#abb5a9; font-size:12px; margin:16px 0 6px }
	.move-list { overflow:auto; max-height:calc(100svh - 340px); min-height:100px; font-size:15px; scrollbar-width:thin }
	dialog .move-list { max-height:calc(100dvh - 130px) }
	.move-list p { color:#abb5a9; font-size:14px }
	.pair:nth-child(odd) { background:#222821 }
	.pair span,.move-heading span { padding:7px 5px }
	.pair span:first-child { color:#98a295; font-size:12px }
	.latest { background:#543d2b; color:#ffddbb; border-radius:5px }
	.result { display:block; text-align:center; margin-top:14px; color:#ebc297 }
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
		.playing [role=alert] { color:#efbd8f; font-size:14px }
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

