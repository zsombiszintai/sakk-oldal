<script lang="ts">
	import { onMount } from 'svelte';
	import { auth } from '#lib/auth.svelte.js';

	const durations = [1, 3, 5, 10];
	const increments = [0, 2, 5];
	const files = 'abcdefgh';
	import { Chess, type Square, type Color } from 'chess.js';
	type Game = {
		id: string; color: Color; opponent: string; fen: string;
		time: Record<Color, number>; moves: string[]; result: string;
	};
	const symbols = { k:'♚', q:'♛', r:'♜', b:'♝', n:'♞', p:'♟' };
	let ready = $state(false);
	let selected = $state('5+0');
	let waiting = $state(false);
	let code = $state('');
	let invite = $state('');
	let busy = $state(false);
	let message = $state('');
	let offline = $state(false);
	let game = $state<Game>();
	let from = $state<Square>();
	let promote = $state<Square>();
	let elapsed = $state(0);
	let synced = 0;
	let sequence = 0;
	const board = $derived(new Chess(game?.fen));
	const black = $derived(game?.color === 'b');
	const mine = $derived(game && !game.result && board.turn() === game.color);
	const squares = $derived(board.board().flat().map((piece,i) => ({
		row: Math.floor(i/8), column: i%8, coordinate: (files[i%8]+(8-Math.floor(i/8))) as Square,
		piece: piece && symbols[piece.type], white: piece?.color === 'w'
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
			if (data.error) message = data.error;
			if (data.game?.fen !== game?.fen || data.game?.result) {
				from = promote = undefined;
				message = data.error || '';
			}
			game = data.game;
			waiting = !!data.waiting;
			code = data.code || '';
			if (data.control) selected = data.control;
			synced = performance.now();
			elapsed = 0;
		} catch {
			if (version === sequence) offline = true;
		} finally {
			if (action === 'state') polling = false;
			else busy = false;
		}
	}
	function clickSquare(to: Square) {
		if (!mine || busy || promote) return;
		const move = moves.find(m => m.to === to);
		if (move?.promotion) promote = to;
		else if (move) void send('move', to);
		else from = from !== to && board.get(to)?.color === game?.color ? to : undefined;
	}

	onMount(() => {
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

<main class="mx-auto grid max-w-[1440px] grid-cols-[minmax(0,1fr)_272px] items-start gap-9 p-8 max-[1100px]:grid-cols-[minmax(0,1fr)_230px] max-[1100px]:gap-5 max-[1100px]:p-6 max-[850px]:grid-cols-1 max-[850px]:p-5 max-[480px]:p-3">
	<section class="mt-[58px] rounded-xl border border-solid border-[#2a302b] bg-[#181d19] px-5 pt-6 pb-[18px] max-[1100px]:px-[14px] max-[850px]:mt-0" aria-labelledby="game-title">
		<p class="m-0 mb-2.5 text-[9px] font-semibold tracking-[.16em] text-[#b58a68]">{game || waiting ? selected : 'ÚJ MECCS'}</p>
		<h1 class="m-0 text-[23px] font-semibold tracking-[-.6px]" id="game-title" aria-live="polite">
			{game ? game.result || (mine ? 'Te következel' : 'Az ellenfél lép') : waiting ? (code ? 'Várakozás barátra' : 'Ellenfél keresése…') : 'Játék indítása'}
		</h1>
		{#if game}
			<p>{black ? 'Sötéttel' : 'Világossal'} játszol. {board.inCheck() && !game.result ? 'Sakk!' : ''}</p>
			{#if promote}
				<p>Válassz bábut!</p>
				{#each ['q','r','b','n'] as piece}
					<button class="action" disabled={busy} onclick={() => send('move', promote, piece)}>{symbols[piece as keyof typeof symbols]}</button>
				{/each}
			{/if}
			{#if game.moves.length}
				<p class="max-h-44 overflow-auto text-sm leading-6 text-[#dec6ae]">{game.moves.map((m,i) => (i%2 ? '' : (i/2+1)+'. ')+m).join(' ')}</p>
			{/if}
			{#if game.result}
				<button class="action" disabled={busy} onclick={() => send('leave')}>Új parti</button>
			{:else}
				<button class="action secondary" disabled={busy} onclick={() => confirm('Feladod a partit?') && send('resign')}>Feladás</button>
			{/if}
		{:else if waiting}
			{#if code}<p>Küldd el ezt a kódot a másik játékosnak.</p><strong class="select-all font-mono text-2xl tracking-wider">{code}</strong>{/if}
			<button class="action secondary" disabled={busy} onclick={() => send('cancel')}>Mégse</button>
		{:else}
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
			<p class="mt-3 mb-0 text-[10px] leading-relaxed text-[#899588]">Perc + lépésenkénti másodperc bónusz.</p>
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

	<section class="order-first min-w-0 w-full max-w-[min(760px,calc(100svh-180px))] justify-self-center max-[1100px]:max-w-[760px]">
		<div class="mb-[14px] flex min-h-11 items-center gap-3 max-[480px]:gap-2">
			<img class="size-11 shrink-0 rounded-full [clip-path:circle(41%)] scale-[1.2] border-0 bg-transparent object-cover shadow-none outline-none ring-0 max-[480px]:size-8" src="/images/default-avatar.png" alt="Opponent avatar" width="44" height="44" />
			<div class="flex min-w-0 flex-col gap-1.5 [&>strong]:text-sm [&>strong]:font-semibold [&>strong]:[overflow-wrap:anywhere] [&>span]:flex [&>span]:items-center [&>span]:gap-[5px] [&>span]:text-[11px] [&>span]:text-[#899588]"><strong>{game?.opponent || 'Ellenfél'}</strong></div>
			<span class="ml-auto rounded-[5px] bg-[#252b25] px-[18px] py-2.5 text-[25px] font-semibold text-[#899588] tabular-nums max-[480px]:px-2 max-[480px]:text-[19px]">{clock(black ? 'w':'b')}</span>
		</div>
		<div class="grid aspect-square grid-cols-8 overflow-hidden rounded-[5px] shadow-[0_12px_32px_#0003] [container-type:inline-size]" role="group" aria-label="Sakktábla">
			{#each black ? [...squares].reverse() : squares as square, i}
				<button aria-label={square.coordinate + ' ' + (square.piece || '')} disabled={!mine || busy}
					onclick={() => clickSquare(square.coordinate)}
					class={['border-0 p-0 enabled:cursor-pointer relative flex aspect-square items-center justify-center', (square.row + square.column) % 2 === 1 ? 'bg-[#886247] text-[#e5d6bb]' : 'bg-[#e5d6bb] text-[#886247]']}>
					{#if from === square.coordinate || moves.some(m => m.to === square.coordinate)}<span class="absolute inset-0 bg-lime-400/40"></span>{/if}
					{#if i%8 === 0}<span class="absolute top-[5px] left-1 z-10 text-[clamp(8px,1.6cqi,12px)] leading-none font-semibold" aria-hidden="true">{8 - square.row}</span>{/if}
					{#if i >= 56}<span class="absolute right-1 bottom-[3px] z-10 text-[clamp(8px,1.6cqi,12px)] leading-none font-semibold" aria-hidden="true">{files[square.column]}</span>{/if}
					{#if square.piece}<span class={['select-none text-[10.5cqi] leading-none [font-family:Segoe_UI_Symbol,Noto_Sans_Symbols_2,serif] drop-shadow-[0_2px_1px_#0004]', square.white ? 'text-[#fff8e7] [-webkit-text-stroke:1px_#574332]' : 'text-[#30251e] [-webkit-text-stroke:1px_#1c1713]']} aria-hidden="true">{square.piece}</span>{/if}
				</button>
			{/each}
		</div>
		<div class="mt-[14px] flex min-h-11 items-center gap-3 max-[480px]:gap-2">
			<img class="size-11 shrink-0 rounded-full [clip-path:circle(41%)] scale-[1.2] border-0 bg-transparent object-cover shadow-none outline-none ring-0 max-[480px]:size-8" src="/images/default-avatar.png" alt="Saját profilkép" width="44" height="44" />
			<div class="flex min-w-0 flex-col gap-1.5 [&>strong]:text-sm [&>strong]:font-semibold [&>strong]:[overflow-wrap:anywhere] [&>span]:flex [&>span]:items-center [&>span]:gap-[5px] [&>span]:text-[11px] [&>span]:text-[#899588]"><strong>{ready && auth.username ? auth.username : 'Vendég'}</strong></div>
			<span class="ml-auto rounded-[5px] bg-[#e9e3d5] px-[18px] py-2.5 text-[25px] font-semibold text-[#332c24] tabular-nums max-[480px]:px-2 max-[480px]:text-[19px]" aria-label="Saját idő">{clock(black ? 'b':'w')}</span>
		</div>
	</section>
</main>
<style>
	.action { width:100%; margin-top:12px; padding:12px; border:1px solid #977254; border-radius:7px; background:#825635; color:#fff5e9; font-weight:600; cursor:pointer }
	.secondary { background:#252b25 }
	.action:hover { border-color:#e2bf9f }
	.action:disabled { opacity:.6 }
</style>

