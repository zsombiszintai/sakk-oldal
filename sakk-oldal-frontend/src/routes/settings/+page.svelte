<script lang="ts">
	import { onMount } from 'svelte';

	let enabled = $state(false);
	let password = $state('');
	let error = $state('');
	let ready = $state(false);

	onMount(() => {
		enabled = localStorage.getItem('funMode') === 'on';
		ready = true;
	});

	function toggle(event: SubmitEvent) {
		event.preventDefault();
		if (!enabled && password !== 'siu') {
			error = 'Hibás jelszó. Próbáld újra!';
			return;
		}
		if (enabled) localStorage.removeItem('funMode');
		else localStorage.setItem('funMode', 'on');
		enabled = !enabled;
		password = error = '';
	}
</script>

<svelte:head><title>Beállítások · Sakk</title></svelte:head>

<main class="mx-auto max-w-xl px-5 py-10">
	<h1 class="mb-6 text-2xl font-bold">Beállítások</h1>
	<form onsubmit={toggle} class="rounded-xl border border-[#343b32] bg-[#181d19] p-6">
		<div class="flex items-center justify-between">
			<h2 class="text-xl font-semibold">Fun mode</h2>
			<span role="status" class="text-sm" style:color={enabled ? '#b7cf8e' : '#a2aca2'}>
				{enabled ? 'Bekapcsolva' : 'Kikapcsolva'}
			</span>
		</div>
		<p class="mt-2 mb-5 text-sm text-[#a2aca2]">Hibás lépésnél egy másodpercre felugrik egy kép a sakktábla fölé.</p>
		{#if !enabled}
			<label class="block text-sm">Jelszó a bekapcsoláshoz
				<input type="password" required autocomplete="off" bind:value={password}
					oninput={() => error = ''} aria-invalid={!!error}
					class="mt-2 block w-full rounded-md border border-[#454d42] bg-[#101311] p-3" />
			</label>
			{#if error}<p role="alert" class="mt-2 text-sm text-red-300">{error}</p>{/if}
		{/if}
		<button disabled={!ready} class="mt-4 cursor-pointer rounded-md bg-[#825635] px-5 py-3 font-semibold text-[#fff5e9] hover:bg-[#996844]">
			{enabled ? 'Kikapcsolás' : 'Bekapcsolás'}
		</button>
	</form>
</main>
