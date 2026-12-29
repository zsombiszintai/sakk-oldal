<script lang="ts">
	import './game.css';
	import { profile, category, categories } from '#lib/profile.svelte.js';
	import { auth } from '#lib/auth.svelte.js';
	import { tick } from 'svelte';
	import Piece from './Piece.svelte';
	import { createGame, files } from './game.svelte.js';

	const session = createGame();
	const { send, clock, seek, cancelPremoves, startGesture, moveGesture, endGesture, clickSquare } = session;
	const game = $derived(session.game);
	const count = $derived(session.count);
	const ply = $derived(session.ply);
	const busy = $derived(session.busy);
	const black = $derived(session.black);
	const drag = $derived(session.drag);
	const durations = [1, 3, 5, 10];
	const increments = [0, 2, 5];
	const names = { k:'király', q:'vezér', b:'futó', n:'huszár', r:'bástya', p:'gyalog' };
	const promotions = { q:'Vezér', r:'Bástya', b:'Futó', n:'Huszár' } as const;
	let drawer = $state<HTMLDialogElement>();
	let resignDialog = $state<HTMLDialogElement>();

	$effect(() => {
		const index = ply;
		void tick().then(() => { if (index === ply) scrollHistory(); });
	});

	function scrollHistory() {
		for (const list of document.querySelectorAll<HTMLElement>('.move-list')) {
			const current = list.querySelector<HTMLElement>('.latest');
			if (!current) { list.scrollTop = 0; continue; }
			const offset = current.getBoundingClientRect().top - list.getBoundingClientRect().top;
			if (offset < 0 || offset + current.offsetHeight > list.clientHeight)
				list.scrollTop += offset - list.clientHeight / 2;
		}
	}
</script>

<svelte:window onkeydown={session.navigate} />

<svelte:head>
	<title>Játék indítása · Sakk</title>
	<meta name="description" content="Válassz időbeosztást." />
</svelte:head>

{#snippet captures(color: 'w' | 'b')}
	{@const row = session.score[color]}
	{#if row.pieces.length || row.lead}
		<div class="flex h-5 min-w-0 items-center gap-1">
			{#if row.pieces.length}
				<div class="flex min-w-0 items-center pr-2" role="img"
					aria-label={'Leütött bábuk: ' + row.pieces.map(type => names[type]).join(', ')}>
					{#each row.pieces as piece, i}
						<div class="relative h-5 w-3 min-w-0" class:ml-1={i > 0 && row.pieces[i-1] !== piece}>
							<div class={['absolute size-5', color === 'w' && 'drop-shadow-[0_0_1px_white]']}>
								<Piece {piece} white={color === 'b'} />
							</div>
						</div>
					{/each}
				</div>
			{/if}
			{#if row.lead > 0}
				<span class="shrink-0 text-xs font-semibold text-leaf-300 tabular-nums">+{row.lead}</span>
			{/if}
		</div>
	{/if}
{/snippet}

{#snippet history()}
	<div class="move-heading"><span>#</span><span>Világos</span><span>Sötét</span></div>
	<div class="move-list">
		{#each Array(Math.ceil(count/2)) as _, i}
			<div class="pair">
				<span>{i+1}.</span>
				{#each [i*2+1, i*2+2] as index}
					{#if index <= count}
						<button class:latest={ply === index} aria-current={ply === index ? 'step' : undefined}
							disabled={busy} onclick={() => { seek(index); drawer?.close(); }}>
							{game?.moves[index-1]}
						</button>
					{/if}
				{/each}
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
				<h1 id="game-title">Lépések <small>{game.rated ? categories[category(session.selected)] : 'Privát'} · {session.selected}</small></h1>
				{@render history()}
			</div>
			<nav class="timeline" aria-label="Lépések visszanézése">
				<button aria-label="Kezdőállás" disabled={busy || !ply} onclick={() => seek(0)}>«</button>
				<button aria-label="Előző lépés" disabled={busy || !ply} onclick={() => seek(ply-1)}>‹</button>
				<span class="text-xs tabular-nums" aria-live="polite">{ply} / {count}</span>
				<button aria-label="Következő lépés" disabled={busy || ply === count} onclick={() => seek(ply+1)}>›</button>
				<button aria-label="Legutóbbi állás" disabled={busy || ply === count} onclick={() => seek(count)}>»</button>
			</nav>
			{#if ply < count}
				<button class="action col-span-full" disabled={busy} onclick={() => seek(count)}>
					{game.result ? 'Végállás' : 'Vissza az élő partihoz'}
				</button>
			{/if}
			{#if session.premoves.length}
				<button class="action secondary col-span-full" onclick={cancelPremoves}>
					Premove ({session.premoves.length}) · Törlés
				</button>
			{/if}
			<button class="action secondary history-toggle" onclick={() => {drawer?.showModal(); scrollHistory()}}>
				Lépések {count ? '· '+count : ''}
			</button>
			<dialog class="history-drawer" bind:this={drawer} aria-label="Lépések">
				<header>Lépések · {session.selected}<button aria-label="Bezárás" onclick={() => drawer?.close()}>×</button></header>
				{@render history()}
			</dialog>
			{#if game.result}<strong class="result" role="status">{game.result}</strong>{/if}
			{#if game.result}
				<button class="action" disabled={busy} onclick={() => send('leave')}>Új mérkőzés</button>
			{:else}
				<div class="resign-area">
					<button class="resign" disabled={busy} onclick={() => resignDialog?.showModal()}>Feladás</button>
				</div>
				<dialog class="resign-dialog" bind:this={resignDialog} aria-labelledby="resign-title" aria-describedby="resign-text">
					<h2 id="resign-title" class="m-0 text-xl">Feladod a partit?</h2>
					<p id="resign-text" class="my-4 text-sm leading-relaxed text-stone-300">
						{game.opponent} nyer. A feladás nem vonható vissza.
					</p>
					<div class="grid grid-cols-2 gap-3">
						<button class="action secondary" onclick={() => resignDialog?.close()}>Mégse</button>
						<button class="resign" disabled={busy} onclick={() => { resignDialog?.close(); void send('resign'); }}>Feladom</button>
					</div>
				</dialog>
			{/if}
		{:else if session.waiting}
			<h1 id="game-title">{session.code ? 'Várakozás barátra' : 'Ellenfél keresése…'}</h1>
			<p>{session.selected}</p>
			{#if session.code}<p>Küldd el ezt a kódot a másik játékosnak.</p><strong class="select-all font-mono text-2xl tracking-wider">{session.code}</strong>{/if}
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
									<input class="sr-only" type="radio" name="time-control" value={duration + '+' + bonus} bind:group={session.selected} aria-label={duration + ' perc, ' + bonus + ' másodperc lépésenkénti időbónusz'} />
									<span>{duration}<span class="font-normal text-stone-400"> + </span>{bonus}</span>
								</label>
							{/each}
						</div>
					</div>
				{/each}
			</div>
		</fieldset>
		{#if session.ready && auth.authenticated}
			<button class="action" disabled={busy} onclick={() => send('find')}>Ellenfél keresése</button>
			<button class="action secondary" disabled={busy} onclick={() => send('host')}>Privát szoba létrehozása</button>
			<form class="mt-4 flex gap-1" onsubmit={e => { e.preventDefault(); void send('join'); }}>
				<input class="min-w-0 w-full rounded-md bg-surface px-2 text-sm text-inherit focus:outline-none!" aria-label="Szobakód" placeholder="Szobakód" maxlength="10" bind:value={session.invite} />
				<button class="rounded-md bg-wood p-2 text-sm" disabled={busy || session.invite.trim().length !== 10}>Belépés</button>
			</form>
		{:else}
			<button class="action" disabled={!session.ready || auth.loading} onclick={auth.login}>Bejelentkezés a játékhoz</button>
		{/if}
		{/if}
		{#if session.offline || session.message || (session.ready && auth.error)}
			<p role="alert">{session.offline ? 'Kapcsolódási hiba. Újrapróbálkozás…' : session.message || auth.error}</p>
		{/if}
	</section>

	<section class="table-area order-first min-w-0 w-full max-w-[min(760px,calc(100svh-180px))] justify-self-center max-[1100px]:max-w-[760px]">
		<div class:running={game && !game.result && !session.mine} class="player mb-[14px] flex min-h-11 items-center gap-3 max-[480px]:gap-2">
			<img class="size-11 shrink-0 rounded-full [clip-path:circle(41%)] scale-[1.2] border-0 bg-transparent object-cover shadow-none outline-none ring-0 max-[480px]:size-8" src="/images/default-avatar.png" alt="Opponent avatar" width="44" height="44" />
			<div class="flex min-w-0 flex-1 flex-col">
				<strong class="truncate text-sm font-semibold">{game?.opponent || 'Ellenfél'}{#if game?.ratings}&nbsp;({game.ratings[black?'w':'b']}){/if}</strong>
				{@render captures(black ? 'w' : 'b')}
			</div>
			<span class="ml-auto rounded-[5px] bg-surface px-[18px] py-2.5 text-[25px] font-semibold text-stone-400 tabular-nums max-[480px]:px-2 max-[480px]:text-[19px]">{clock(black ? 'w':'b')}</span>
		</div>
		<div class="board grid aspect-square grid-cols-8 overflow-hidden rounded-[5px] shadow-xl [container-type:inline-size]" role="group" aria-label="Sakktábla">
			{#each black ? [...session.squares].reverse() : session.squares as square, i}
				<button aria-label={square.coordinate + ' ' + (square.piece ? (square.white ? 'világos ' : 'sötét ') + names[square.piece] : '')} disabled={!session.playable}
					oncontextmenu={e => { if (session.premoves.length) { e.preventDefault(); cancelPremoves(); } }}
					data-square={square.coordinate}
					onpointerdown={e => startGesture(e,square.coordinate)}
					onpointermove={moveGesture} onpointerup={endGesture}
					onpointercancel={session.cancelGesture}
					onclick={e => { if (!e.detail) clickSquare(square.coordinate); }}
					class:last={session.lastMove?.slice(0,2) === square.coordinate || session.lastMove?.slice(2,4) === square.coordinate}
					class:queued={session.highlighted.has(square.coordinate)}
					class:chosen={session.from === square.coordinate}
					class:danger={square.piece === 'k' && square.white === (session.shown.turn()==='w') && session.shown.inCheck()}
					class={['border-0 p-0 enabled:cursor-pointer relative flex aspect-square items-center justify-center', (square.row + square.column) % 2 === 1 ? 'bg-wood text-cream' : 'bg-cream text-wood']}>
					{#if session.moves.some(m => m.to === square.coordinate)}<span class="target" class:capture={!!square.piece}></span>{/if}
					{#if i%8 === 0}<span class="absolute top-[5px] left-1 z-10 text-[clamp(8px,1.6cqi,12px)] leading-none font-semibold" aria-hidden="true">{8 - square.row}</span>{/if}
					{#if i >= 56}<span class="absolute right-1 bottom-[3px] z-10 text-[clamp(8px,1.6cqi,12px)] leading-none font-semibold" aria-hidden="true">{files[square.column]}</span>{/if}
					{#if square.piece}
						<span class="figure" class:dragging={drag && session.from === square.coordinate}><Piece piece={square.piece} white={square.white}/></span>
					{/if}
				</button>
			{/each}
			{#if session.funMode}
				<img data-fun-mode src="/images/fun-mode.jpg" alt=""
					class="pointer-events-none absolute inset-0 z-30 m-auto w-2/5 rounded-xl opacity-0 shadow-2xl" />
			{/if}
			{#if session.promote}
				<div class="promotion">
					<div>
						<strong>Gyalogátváltozás</strong>
						{#each Object.entries(promotions) as [key, name]}
							<button disabled={busy} onclick={() => session.promote && session.submitMove(session.promote, key)}>
								<span><Piece piece={key as keyof typeof promotions} white={!black}/></span>{name}
							</button>
						{/each}
						<button disabled={busy} onclick={session.clearSelection}>Mégse</button>
					</div>
				</div>
			{/if}
		</div>
		<div class:running={!!session.mine} class="player mt-[14px] flex min-h-11 items-center gap-3 max-[480px]:gap-2">
			<img class="size-11 shrink-0 rounded-full [clip-path:circle(41%)] scale-[1.2] border-0 bg-transparent object-cover shadow-none outline-none ring-0 max-[480px]:size-8" src="/images/default-avatar.png" alt="Saját profilkép" width="44" height="44" />
			<div class="flex min-w-0 flex-1 flex-col">
				<strong class="truncate text-sm font-semibold">{#if session.ready && auth.username}<a href="/profile">{auth.username}{#if game?.ratings || profile.data}&nbsp;({game?.ratings?.[black?'b':'w'] ?? profile.data?.ratings[category(session.selected)]}){/if}</a>{:else}Vendég{/if}</strong>
				{@render captures(black ? 'b' : 'w')}
			</div>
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
		fieldset h2 { display:none }
		label, form button { min-height:44px }
		input { font-size:16px }
		.playing { padding:0 6px 12px; display:flex; flex-direction:column; gap:0; align-items:center }
		.table-area { max-width:min(100%,calc(100svh - 220px)) }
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

