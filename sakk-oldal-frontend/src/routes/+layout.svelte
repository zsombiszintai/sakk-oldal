<script lang="ts">
	import '../app.css';
	import { profile, refreshProfile } from '#lib/profile.svelte.js';
	import { onMount } from 'svelte';
	import { page } from '$app/state';
	import { auth } from '#lib/auth.svelte.js';
	import type { LayoutProps } from './$types';

	let { children }: LayoutProps = $props();
	let expanded = $state(true);
	let ready = $state(false);
	onMount(() => { ready = true; });
	$effect(() => {
		if (ready && auth.authenticated) {
			if (page.url.pathname === '/profile' || !profile.data && !profile.error && !profile.loading)
				void refreshProfile();
		} else profile.data = undefined;
	});
</script>

<div class="app-shell" class:collapsed={!expanded}>
	<aside aria-label="Oldalsáv">
		<div class="sidebar-header">
			<a class="brand" href="/dashboard" aria-label="Sakk kezdőoldal">
				<span class="brand-icon" aria-hidden="true">♞</span>
				{#if expanded}<span class="brand-name">sakk</span>{/if}
			</a>
		</div>

		<button class="toggle" onclick={() => expanded = !expanded} aria-expanded={expanded}
			aria-controls="sidebar-menu" aria-label={expanded ? 'Menü összecsukása' : 'Menü kinyitása'}
			title={expanded ? 'Menü összecsukása' : 'Menü kinyitása'}>
			<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" aria-hidden="true">
				<rect x="3" y="4" width="18" height="16" rx="3" /><path d="M9 4v16" />
				<path d={expanded ? 'm16 9-3 3 3 3' : 'm13 9 3 3-3 3'} />
			</svg>
		</button>

		<nav id="sidebar-menu" aria-label="Főmenü">
			{#if expanded}<p class="menu-label">MENÜ</p>{/if}
			<a class="nav-item" href="/game" aria-current={page.url.pathname === '/game' ? 'page' : undefined} title="Játék indítása" aria-label="Játék indítása">
				<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round" aria-hidden="true">
					<path d="m8 4 4-2 1 4 5 5-2 3h-4l-3 5h9v3H5v-3l3-7-3-2 3-6Z" /><path d="M10 7h.01" stroke-linecap="round" />
				</svg>
				{#if expanded}<span>Játék</span>{/if}
			</a>
			<a class="nav-item" href="/profile" aria-current={page.url.pathname === '/profile' ? 'page' : undefined} title="Profil" aria-label="Profil">
				<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" aria-hidden="true">
					<circle cx="12" cy="8" r="4" /><path d="M4 21v-2a8 8 0 0 1 16 0v2" />
				</svg>
				{#if expanded}<span>Profil</span>{/if}
			</a>
			<a class="nav-item" href="/friends" aria-current={page.url.pathname === '/friends' ? 'page' : undefined} title="Barátok" aria-label="Barátok">
				<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" aria-hidden="true">
					<circle cx="9" cy="8" r="3.5"/><path d="M2 21v-2a7 7 0 0 1 14 0v2M16 5a3.5 3.5 0 0 1 0 7m2 2q4 1 4 7"/>
				</svg>
				{#if expanded}<span>Barátok</span>{/if}
			</a>
			<a class="nav-item" href="/settings" aria-current={page.url.pathname === '/settings' ? 'page' : undefined} title="Beállítások" aria-label="Beállítások">
				<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" aria-hidden="true">
					<path d="M3 7h3m6 0h9M3 17h9m6 0h3"/><circle cx="9" cy="7" r="3"/><circle cx="15" cy="17" r="3"/>
				</svg>
				{#if expanded}<span>Beállítások</span>{/if}
			</a>
		</nav>

		<div class="account">
			{#if ready && auth.authenticated && expanded}
				<a class="username" href="/profile">{auth.username}</a>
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
		{@render children()}
	</div>
</div>

<style>
	:global(*) { box-sizing: border-box; }
	:global(body) { margin: 0; background: #101311; color: #eceee9; font-family: Inter, system-ui, sans-serif; }
	:global(button), :global(a) { -webkit-tap-highlight-color: transparent; }
	:global(button) { font: inherit; }
	:global(:focus-visible) { outline: 2px solid #b7cf8e; outline-offset: 4px; }
	.app-shell { --sidebar-width: 256px; display: grid; grid-template-columns: var(--sidebar-width) minmax(0, 1fr); min-height: 100svh; transition: grid-template-columns 180ms ease; }
	.app-shell.collapsed { --sidebar-width: 80px; }
	aside { display: flex; flex-direction: column; min-width: 0; min-height: 100svh; padding: 0 14px 20px; background: #181d19; border-right: 1px solid #2a302b; }
	.sidebar-header { height: 96px; display: flex; align-items: center; padding: 0 10px; }
	.brand { color: #eceee9; display: flex; align-items: center; gap: 12px; text-decoration: none; }
	.brand-icon { color: #a47755; font-size: 38px; line-height: 1; width: 32px; text-align: center; }
	.brand-name { font-size: 27px; font-weight: 750; letter-spacing: -1px; }
	.toggle, .nav-item, .account-button { display: flex; align-items: center; width: 100%; height: 46px; padding: 0 15px; gap: 12px; border: 0; border-radius: 8px; background: transparent; color: #a2aca2; text-align: left; white-space: nowrap; }
	svg { flex-shrink: 0; }
	.toggle { font-size: 12px; cursor: pointer; }
	.toggle:hover, .account-button:hover:enabled { background: #252e26; color: #eceee9; }
	nav { margin-top: 32px; }
	.menu-label { margin: 0 15px 12px; color: #758075; font-size: 10px; letter-spacing: .15em; font-weight: 650; }
	.nav-item { margin-top: 6px; font-size: 14px; color: #96a194; cursor: default; }
	a.nav-item { text-decoration: none; cursor: pointer; }
	a.nav-item:hover, a.nav-item[aria-current="page"] { background: #30271f; color: #c99b76; }
	.username span { color:#dbb592 }
	.account { margin-top: auto; padding-top: 24px; }
	.username { display:block; color:inherit; text-decoration:none; padding: 0 15px; font-size: 13px; overflow-wrap: anywhere; }
	.account-button { cursor: pointer; font-size: 13px; border: 1px solid #333d33; }
	.account-button:disabled { opacity: .5; cursor: default; }
	.collapsed .sidebar-header { justify-content: center; padding: 0; }
	.collapsed .toggle, .collapsed .nav-item, .collapsed .account-button { justify-content: center; padding: 0; gap: 0; }
	.collapsed nav { margin-top: 54px; }
	.workspace { min-width: 0; }
	@media (prefers-reduced-motion: reduce) { .app-shell { transition: none; } }

	@media (max-width: 850px), (max-height:540px) and (orientation:landscape) {
		.app-shell, .app-shell.collapsed { display:block; }
		aside { min-height:0; height:52px; padding:0 12px; flex-direction:row; align-items:center; gap:12px; border:0; border-bottom:1px solid #30372f; }
		.sidebar-header { height:auto; padding:0; }
		.brand-icon { font-size:30px; }
		.toggle, .menu-label, .username, .nav-item:disabled, .account-button span { display:none; }
		nav, .collapsed nav { display:flex; margin:0 0 0 auto; }
		.account { margin:0; padding:0; }
		.account-button, .nav-item { width:auto; height:40px; margin:0; padding:0 10px; gap:6px; }
	}
	@media(max-width:680px) {
		.nav-item span { display:none }
	}
	@media(max-width:400px) {
		.brand-name { display:none }
		aside { gap:3px; padding:0 6px }
		.nav-item { padding:0 7px }
	}
</style>
