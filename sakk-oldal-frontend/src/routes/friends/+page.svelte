<script lang="ts">
	import { profileLink } from '../profile/profile.svelte.js';
	import { auth } from '#lib/auth.svelte.js';
	import { createFriends } from './friends.svelte.js';
	import { goto } from '$app/navigation';

	const friends = createFriends();
	let username = $state('');
</script>

<svelte:head><title>Barátok · Sakk</title></svelte:head>

<main class="mx-auto max-w-2xl px-4 py-10">
	<h1 class="mt-0 mb-6 text-2xl">Barátok</h1>
	{#if auth.loading}
		<p>Betöltés…</p>
	{:else if !auth.authenticated}
		<button class="action" onclick={auth.login}>Bejelentkezés</button>
	{:else}
		<section class="rounded-xl border border-solid border-panel-border bg-panel p-5">
			<form onsubmit={e => { e.preventDefault(); if (username.trim()) void goto(profileLink(username.trim())); }}>
				<label for="username" class="text-sm font-semibold">Játékos keresése</label>
				<div class="mt-2 flex gap-2">
					<input id="username" class="min-w-0 flex-1 rounded-lg border border-solid border-panel-border bg-surface px-3 text-inherit"
						placeholder="Pontos felhasználónév" bind:value={username} maxlength="255" />
					<button class="action" disabled={!username.trim()}>Keresés</button>
				</div>
			</form>
			{#if friends.error}
				<p role="alert">{friends.error} <button class="action" onclick={friends.load}>Újra</button></p>
			{:else if friends.loading}
				<p>Barátok betöltése…</p>
			{:else}
				{#if friends.incoming.length}
					<h2 class="mt-8 mb-2 text-base">Beérkezett kérelmek</h2>
					{#each friends.incoming as item (item.id)}
						<div class="flex flex-wrap items-center gap-2 py-2">
							<a class="mr-auto text-leaf-300 wrap-anywhere" href={profileLink(item.sender)}>{item.sender}</a>
							<button class="action" disabled={friends.saving} onclick={() => friends.resolve(item.id, true)}>Elfogadás</button>
							<button class="remove" disabled={friends.saving} onclick={() => friends.resolve(item.id, false)}>Elutasítás</button>
						</div>
					{/each}
				{/if}
				{#if friends.outgoing.length}
					<h2 class="mt-8 mb-2 text-base">Elküldött kérelmek</h2>
					{#each friends.outgoing as item (item.id)}
						<a class="block py-2 text-leaf-300 wrap-anywhere" href={profileLink(item.recipient)}>{item.recipient}</a>
					{/each}
				{/if}
				<h2 class="mt-8 mb-2 text-base">Barátlista ({friends.names.length})</h2>
				{#each friends.names as name (name)}
					<div class="flex items-center gap-3 border-0 border-t border-solid border-panel-border py-3">
						<a class="flex min-w-0 flex-1 items-center gap-2 text-inherit no-underline hover:text-leaf-300" href={profileLink(name)}>
							<img src="/images/default-avatar.png" alt="" class="size-10 rounded-full" />
							<span class="truncate">{name}</span>
						</a>
						<button class="remove" disabled={friends.saving} onclick={() => friends.remove(name)}>Eltávolítás</button>
					</div>
				{:else}
					<p class="text-sm text-stone-400">A lista még üres. Barátkérelmet a játékos profilján küldhetsz.</p>
				{/each}
			{/if}
		</section>
	{/if}
</main>

<style>
	button { cursor:pointer; padding:10px 14px; border-radius:8px; border:0; color:inherit; font-size:14px }
	.action { background:var(--color-wood) }
	.remove { background:var(--color-surface) }
	.remove:hover { color:var(--color-red-300, #fca5a5) }
	button:disabled { opacity:.5; cursor:default }
</style>
