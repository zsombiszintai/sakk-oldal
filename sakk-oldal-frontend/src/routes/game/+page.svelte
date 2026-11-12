<script lang="ts">
	import { onMount } from 'svelte';
	import { auth } from '#lib/auth.svelte.js';

	const durations = [1, 3, 5, 10];
	const increments = [0, 2, 5];
	const files = 'abcdefgh';
	const backRank = ['♜', '♞', '♝', '♛', '♚', '♝', '♞', '♜'];
	const squares = Array.from({ length: 64 }, (_, index) => {
		const row = Math.floor(index / 8);
		const column = index % 8;
		return {
			row, column,
			coordinate: files[column] + (8 - row),
			piece: row === 0 || row === 7 ? backRank[column] : row === 1 || row === 6 ? '♟' : '',
			white: row >= 6
		};
	});
	let selected = $state('5+0');
	let ready = $state(false);
	onMount(() => { ready = true; });
	const minutes = $derived(Number(selected.split('+')[0]));
	const increment = $derived(Number(selected.split('+')[1]));
</script>

<svelte:head>
	<title>Játék indítása · Sakk</title>
	<meta name="description" content="Válassz időbeosztást, és készülj a következő sakkpartidra." />
</svelte:head>

<main class="mx-auto grid max-w-[1440px] grid-cols-[minmax(0,1fr)_272px] items-start gap-9 p-8 max-[1100px]:grid-cols-[minmax(0,1fr)_230px] max-[1100px]:gap-5 max-[1100px]:p-6 max-[850px]:grid-cols-1 max-[850px]:p-5 max-[480px]:p-3">
	<section class="mt-[58px] rounded-xl border border-solid border-[#2a302b] bg-[#181d19] px-5 pt-6 pb-[18px] max-[1100px]:px-[14px] max-[850px]:mt-0" aria-labelledby="game-title">
		<p class="m-0 mb-2.5 text-[9px] font-semibold tracking-[.16em] text-[#b58a68]">ÚJ MECCS</p>
		<h1 class="m-0 text-[23px] font-semibold tracking-[-.6px]" id="game-title">Játék indítása</h1>
		<fieldset class="m-0 min-w-0 border-0 p-0" aria-label="Time control">
			<div class="mt-[18px] grid gap-4 max-[850px]:grid-cols-2 max-[480px]:grid-cols-1">
				{#each durations as duration}
					<div class="min-w-0">
						<h2 class="mt-0 mb-[7px] text-[11px] font-normal text-[#a2aca2]">{duration} perc</h2>
						<div class="grid grid-cols-3 gap-1.5">
							{#each increments as bonus}
								<label class="relative flex cursor-pointer items-center justify-center rounded-md border border-solid border-[#343b32] bg-[#222820] px-1 py-[13px] text-[15px] font-semibold whitespace-nowrap tabular-nums hover:border-[#8c694e] focus-within:outline-2 focus-within:outline-offset-3 focus-within:outline-[#b7cf8e] has-checked:border-[#b58a68] has-checked:bg-[#3c2f23] has-checked:text-[#e2bf9f] has-checked:shadow-[inset_0_0_0_1px_#b58a68]">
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
		<button class="mt-[18px] w-full cursor-not-allowed rounded-[7px] border border-solid border-[#73573f] bg-[#523d2d] px-2.5 py-[14px] font-semibold text-[#b9aa9d]" disabled aria-describedby="start-help">{minutes} + {increment}</button>
		<p class="mt-3 mb-0 text-[10px] leading-relaxed text-[#899588]" id="start-help">A partiindítás az ellenfélkeresés bekötése után lesz elérhető.</p>
	</section>

	<section class="order-first min-w-0 w-full max-w-[min(760px,calc(100svh-180px))] justify-self-center max-[1100px]:max-w-[760px]">
		<div class="mb-[14px] flex min-h-11 items-center gap-3 max-[480px]:gap-2">
			<img class="size-11 shrink-0 rounded-full [clip-path:circle(41%)] scale-[1.2] border-0 bg-transparent object-cover shadow-none outline-none ring-0 max-[480px]:size-8" src="/images/default-avatar.png" alt="Opponent avatar" width="44" height="44" />
			<div class="flex min-w-0 flex-col gap-1.5 [&>strong]:text-sm [&>strong]:font-semibold [&>strong]:[overflow-wrap:anywhere] [&>span]:flex [&>span]:items-center [&>span]:gap-[5px] [&>span]:text-[11px] [&>span]:text-[#899588]"><strong>Opponent</strong></div>
			<span class="ml-auto rounded-[5px] bg-[#252b25] px-[18px] py-2.5 text-[25px] font-semibold text-[#899588] tabular-nums max-[480px]:px-2 max-[480px]:text-[19px]">{minutes}:00</span>
		</div>
		<div class="grid aspect-square grid-cols-8 overflow-hidden rounded-[5px] shadow-[0_12px_32px_#0003] [container-type:inline-size]" role="img" aria-label="Sakktábla alapállásban. Világos bábuk alul, sötét bábuk felül.">
			{#each squares as square}
				<div class={['relative flex aspect-square items-center justify-center', (square.row + square.column) % 2 === 1 ? 'bg-[#886247] text-[#e5d6bb]' : 'bg-[#e5d6bb] text-[#886247]']}>
					{#if square.column === 0}<span class="absolute top-[5px] left-1 z-10 text-[clamp(8px,1.6cqi,12px)] leading-none font-semibold" aria-hidden="true">{8 - square.row}</span>{/if}
					{#if square.row === 7}<span class="absolute right-1 bottom-[3px] z-10 text-[clamp(8px,1.6cqi,12px)] leading-none font-semibold" aria-hidden="true">{files[square.column]}</span>{/if}
					{#if square.piece}<span class={['select-none text-[10.5cqi] leading-none [font-family:Segoe_UI_Symbol,Noto_Sans_Symbols_2,serif] drop-shadow-[0_2px_1px_#0004]', square.white ? 'text-[#fff8e7] [-webkit-text-stroke:1px_#574332]' : 'text-[#30251e] [-webkit-text-stroke:1px_#1c1713]']} aria-hidden="true">{square.piece}</span>{/if}
				</div>
			{/each}
		</div>
		<div class="mt-[14px] flex min-h-11 items-center gap-3 max-[480px]:gap-2">
			<img class="size-11 shrink-0 rounded-full [clip-path:circle(41%)] scale-[1.2] border-0 bg-transparent object-cover shadow-none outline-none ring-0 max-[480px]:size-8" src="/images/default-avatar.png" alt="Saját profilkép" width="44" height="44" />
			<div class="flex min-w-0 flex-col gap-1.5 [&>strong]:text-sm [&>strong]:font-semibold [&>strong]:[overflow-wrap:anywhere] [&>span]:flex [&>span]:items-center [&>span]:gap-[5px] [&>span]:text-[11px] [&>span]:text-[#899588]"><strong>{ready && auth.username ? auth.username : 'Vendég'}</strong></div>
			<span class="ml-auto rounded-[5px] bg-[#e9e3d5] px-[18px] py-2.5 text-[25px] font-semibold text-[#332c24] tabular-nums max-[480px]:px-2 max-[480px]:text-[19px]" aria-label="Saját kezdőidő">{minutes}:00</span>
		</div>
	</section>
</main>

