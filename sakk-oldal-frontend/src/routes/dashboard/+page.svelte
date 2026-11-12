<script lang="ts">
	import { onMount } from 'svelte';
	import { auth } from '#lib/auth.svelte.js';

	let ready = $state(false);
	onMount(() => { ready = true; });
</script>

<svelte:head>
	<title>Dashboard · Sakk</title>
	<meta name="description" content="A sakkalkalmazás kezdőoldala." />
</svelte:head>

<header><span class="breadcrumb">Sakk <span aria-hidden="true">/</span> <strong>Dashboard</strong></span></header>
<main>
	<p class="eyebrow">KEZDŐOLDAL</p>
	<h1>Dashboard</h1>
	<p class="intro">Minden parti egy új lehetőség.</p>
	{#if ready && auth.error}
		<div class="auth-error" role="alert">
			<p>{auth.error}</p>
			<a href="/dashboard" data-sveltekit-reload>Újrapróbálkozás</a>
		</div>
	{/if}
</main>

<style>
	header { display: flex; align-items: center; height: 76px; padding: 0 44px; border-bottom: 1px solid #252c25; }
	.breadcrumb { display: flex; align-items: center; gap: 14px; color: #7f8a80; font-size: 12px; }
	.breadcrumb strong { color: #c4ccc2; font-weight: 450; }
	main { padding: 48px 44px; }
	.eyebrow { margin: 0 0 14px; color: #9db777; font-size: 10px; letter-spacing: .16em; font-weight: 650; }
	h1 { margin: 0; font-size: 32px; font-weight: 550; letter-spacing: -1px; }
	.intro { margin-top: 12px; font-size: 14px; color: #899588; }
	.auth-error { max-width: 480px; margin-top: 32px; padding: 16px; border: 1px solid #78554c; border-radius: 8px; color: #e3b5a9; font-size: 13px; }
	.auth-error p { margin-top: 0; }
	.auth-error a { color: inherit; }
	@media (max-width: 640px) {
		header { padding: 0 20px; }
		main { padding: 32px 20px; }
	}
</style>
