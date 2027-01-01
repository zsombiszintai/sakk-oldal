<script lang="ts">
	import AdjustmentsHorizontalOutline from 'flowbite-svelte-icons/AdjustmentsHorizontalOutline.svelte';
	import ArrowLeftToBracketOutline from 'flowbite-svelte-icons/ArrowLeftToBracketOutline.svelte';
	import ArrowRightToBracketOutline from 'flowbite-svelte-icons/ArrowRightToBracketOutline.svelte';
	import ChevronDoubleLeftOutline from 'flowbite-svelte-icons/ChevronDoubleLeftOutline.svelte';
	import ChevronDoubleRightOutline from 'flowbite-svelte-icons/ChevronDoubleRightOutline.svelte';
	import PlayOutline from 'flowbite-svelte-icons/PlayOutline.svelte';
	import UserOutline from 'flowbite-svelte-icons/UserOutline.svelte';
	import UsersOutline from 'flowbite-svelte-icons/UsersOutline.svelte';
	import '../app.css';
	import { profile, refreshProfile } from './profile/profile.svelte.js';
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
			{#if expanded}<ChevronDoubleLeftOutline />{:else}<ChevronDoubleRightOutline />{/if}
		</button>

		<nav id="sidebar-menu" aria-label="Főmenü">
			{#if expanded}<p class="menu-label">MENÜ</p>{/if}
			<a class="nav-item" href="/game" aria-current={page.url.pathname === '/game' ? 'page' : undefined} title="Játék indítása" aria-label="Játék indítása">
				<PlayOutline />
				{#if expanded}<span>Játék</span>{/if}
			</a>
			<a class="nav-item" href="/profile" aria-current={page.url.pathname === '/profile' ? 'page' : undefined} title="Profil" aria-label="Profil">
				<UserOutline />
				{#if expanded}<span>Profil</span>{/if}
			</a>
			<a class="nav-item" href="/friends" aria-current={page.url.pathname === '/friends' ? 'page' : undefined} title="Barátok" aria-label="Barátok">
				<UsersOutline />
				{#if expanded}<span>Barátok</span>{/if}
			</a>
			<a class="nav-item" href="/settings" aria-current={page.url.pathname === '/settings' ? 'page' : undefined} title="Beállítások" aria-label="Beállítások">
				<AdjustmentsHorizontalOutline />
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
				{#if auth.authenticated}<ArrowLeftToBracketOutline />{:else}<ArrowRightToBracketOutline />{/if}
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
	:is(.toggle, .nav-item, .account-button) :global(svg) { flex-shrink: 0; width:22px; height:22px }
	.toggle { font-size: 12px; cursor: pointer; }
	.toggle:hover, .account-button:hover:enabled { background: #252e26; color: #eceee9; }
	nav { margin-top: 32px; }
	.menu-label { margin: 0 15px 12px; color: #758075; font-size: 10px; letter-spacing: .15em; font-weight: 650; }
	.nav-item { margin-top: 6px; font-size: 14px; color: #96a194; cursor: default; }
	a.nav-item { text-decoration: none; cursor: pointer; }
	a.nav-item:hover, a.nav-item[aria-current="page"] { background: #30271f; color: #c99b76; }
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
