<script lang="ts">
	import { onMount } from 'svelte';
	import { auth } from '#lib/auth.svelte.js';

	let expanded = $state(true);
	let ready = $state(false);
	onMount(() => { ready = true; });
</script>

<svelte:head>
	<title>Dashboard · Sakk</title>
	<meta name="description" content="A sakkalkalmazás kezdőoldala." />
</svelte:head>

<div class="dashboard" class:collapsed={!expanded}>
	<aside aria-label="Oldalsáv">
		<div class="sidebar-header">
			<a class="brand" href="/dashboard" aria-label="Sakk kezdőoldal">
				<span class="brand-icon" aria-hidden="true">♞</span>
				{#if expanded}<span class="brand-name">sakk<span class="brand-dot">.</span></span>{/if}
			</a>
		</div>

		<button class="toggle" onclick={() => expanded = !expanded} aria-expanded={expanded}
			aria-controls="sidebar-menu" aria-label={expanded ? 'Menü összecsukása' : 'Menü kinyitása'}
			title={expanded ? 'Menü összecsukása' : 'Menü kinyitása'}>
			<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" aria-hidden="true">
				<rect x="3" y="4" width="18" height="16" rx="3" /><path d="M9 4v16" />
				<path d={expanded ? 'm16 9-3 3 3 3' : 'm13 9 3 3-3 3'} />
			</svg>
			{#if expanded}<span>Menü összecsukása</span>{/if}
		</button>

		<nav id="sidebar-menu" aria-label="Főmenü">
			{#if expanded}<p class="menu-label">MENÜ</p>{/if}
			<button class="nav-item" disabled title="Játék – hamarosan" aria-label="Játék – hamarosan">
				<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round" aria-hidden="true">
					<path d="m8 4 4-2 1 4 5 5-2 3h-4l-3 5h9v3H5v-3l3-7-3-2 3-6Z" /><path d="M10 7h.01" stroke-linecap="round" />
				</svg>
				{#if expanded}<span>Játék</span><span class="soon">Hamarosan</span>{/if}
			</button>
			<button class="nav-item" disabled title="Profil – hamarosan" aria-label="Profil – hamarosan">
				<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" aria-hidden="true">
					<circle cx="12" cy="8" r="4" /><path d="M4 21v-2a8 8 0 0 1 16 0v2" />
				</svg>
				{#if expanded}<span>Profil</span><span class="soon">Hamarosan</span>{/if}
			</button>
		</nav>

		<div class="account">
			{#if ready && auth.authenticated && expanded}
				<p class="username">{auth.username}</p>
			{/if}
			<button class="account-button" disabled={!ready || auth.loading || auth.pending || !!auth.error}
				onclick={() => auth.authenticated ? auth.logout() : auth.login()}
				aria-label={ready && auth.authenticated ? 'Kijelentkezés' : 'Bejelentkezés'}
				title={ready && auth.authenticated ? 'Kijelentkezés' : 'Bejelentkezés'}>
				<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
					<path d="M14 4h5v16h-5M3 12h12m-4-4 4 4-4 4" />
				</svg>
				{#if expanded}<span>{!ready || auth.loading ? 'Kapcsolódás…' : auth.pending ? 'Átirányítás…' : auth.authenticated ? 'Kijelentkezés' : 'Bejelentkezés'}</span>{/if}
			</button>
		</div>
	</aside>

	<div class="workspace">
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
	</div>
</div>

<style>
	:global(*) { box-sizing: border-box; }
	:global(body) { margin: 0; background: #101311; color: #eceee9; font-family: Inter, system-ui, sans-serif; }
	:global(button), :global(a) { -webkit-tap-highlight-color: transparent; }
	:global(button) { font: inherit; }
	:global(:focus-visible) { outline: 2px solid #b7cf8e; outline-offset: 4px; }
	.dashboard { --sidebar-width: 256px; display: grid; grid-template-columns: var(--sidebar-width) minmax(0, 1fr); min-height: 100svh; transition: grid-template-columns 180ms ease; }
	.dashboard.collapsed { --sidebar-width: 80px; }
	aside { display: flex; flex-direction: column; min-width: 0; min-height: 100svh; padding: 0 14px 20px; background: #181d19; border-right: 1px solid #2a302b; }
	.sidebar-header { height: 96px; display: flex; align-items: center; padding: 0 10px; }
	.brand { color: #eceee9; display: flex; align-items: center; gap: 12px; text-decoration: none; }
	.brand-icon { color: #b7cf8e; font-size: 38px; line-height: 1; width: 32px; text-align: center; }
	.brand-name { font-size: 27px; font-weight: 750; letter-spacing: -1px; }
	.brand-dot { color: #b7cf8e; }
	.toggle, .nav-item, .account-button { display: flex; align-items: center; width: 100%; height: 46px; padding: 0 15px; gap: 12px; border: 0; border-radius: 8px; background: transparent; color: #a2aca2; text-align: left; white-space: nowrap; }
	svg { flex-shrink: 0; }
	.toggle { font-size: 12px; cursor: pointer; }
	.toggle:hover, .account-button:hover:enabled { background: #252e26; color: #eceee9; }
	nav { margin-top: 32px; }
	.menu-label { margin: 0 15px 12px; color: #758075; font-size: 10px; letter-spacing: .15em; font-weight: 650; }
	.nav-item { margin-top: 6px; font-size: 14px; color: #96a194; cursor: default; }
	.soon { margin-left: auto; color: #747f72; font-size: 9px; }
	.account { margin-top: auto; padding-top: 24px; }
	.username { padding: 0 15px; font-size: 13px; overflow-wrap: anywhere; }
	.account-button { cursor: pointer; font-size: 13px; border: 1px solid #333d33; }
	.account-button:disabled { opacity: .5; cursor: default; }
	.collapsed .sidebar-header { justify-content: center; padding: 0; }
	.collapsed .toggle, .collapsed .nav-item, .collapsed .account-button { justify-content: center; padding: 0; gap: 0; }
	.collapsed nav { margin-top: 54px; }
	.workspace { min-width: 0; }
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
		.dashboard { --sidebar-width: 220px; }
		header { padding: 0 20px; }
		main { padding: 32px 20px; }
	}
	@media (prefers-reduced-motion: reduce) { .dashboard { transition: none; } }
</style>
