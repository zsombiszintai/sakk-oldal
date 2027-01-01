<script lang="ts">
	import ClockOutline from 'flowbite-svelte-icons/ClockOutline.svelte';
	import FireOutline from 'flowbite-svelte-icons/FireOutline.svelte';
	import RocketOutline from 'flowbite-svelte-icons/RocketOutline.svelte';
	import Archive from './Archive.svelte';
	import { auth } from '#lib/auth.svelte.js';
	import { loadPlayer, profileLink, profile, categories, refreshProfile, type Profile, type Category } from './profile.svelte.js';
	const labels = { win:'Győzelem', draw:'Döntetlen', loss:'Vereség' };
	const resultOrder = ['win', 'draw', 'loss'] as const;
	import { page } from '$app/state';
	import { createFriends } from '../friends/friends.svelte.js';

	const friends = createFriends();
	const username = $derived(page.url.searchParams.get('user') || auth.username);
	const own = $derived(username === auth.username);
	let retry = $state(0);
	const player = $derived.by(() => {
		if (!auth.authenticated || own) return;
		void retry;
		return loadPlayer(username);
	});
	const date = new Intl.DateTimeFormat('hu-HU',{month:'short',day:'numeric',hour:'2-digit',minute:'2-digit'});
</script>

<svelte:head><title>{username || 'Profil'} · Sakk</title></svelte:head>

{#snippet statistics(data: Profile)}
	{@const total = Object.values(data.totals).reduce((a,b) => a+b,0)}
	<div class="ratings">
		{#each Object.entries(categories) as [key,label]}
			<article>
				{#if key==='BLITZ'}<FireOutline />
				{:else if key==='BULLET'}<RocketOutline />
				{:else}<ClockOutline />{/if}
				{label}
				<strong>{data.ratings[key as Category]}</strong>
			</article>
		{/each}
	</div>
	<section>
		<h2>Eredmények <span>{total} mérkőzés</span></h2>
		<div class="bar" aria-hidden="true">
			{#each resultOrder as key}
				{@const n = data.totals[key]}
				<div class={key} style:width={total ? n/total*100+'%' : '0'}></div>
			{/each}
		</div>
		<div class="summary">
			{#each resultOrder as key}
				<div class={key}>{labels[key]} <b>{data.totals[key]}</b></div>
			{/each}
		</div>
	</section>
	{#if own}
		<Archive />
	{/if}
	<section>
		<h2>Legutóbbi mérkőzések</h2>
		{#each data.recent as match}
			<div class="row">
				<div class="opponent">
					<i class:white={match.white} title={match.white?'Világossal':'Sötéttel'}></i>
					<a href={profileLink(match.opponent)}>{match.opponent}</a>{match.opponentRating != null ? ' ('+match.opponentRating+')' : ''}
				</div>
				<time datetime={match.date}>{date.format(new Date(match.date))}</time>
				<span>{match.control}</span>
				<b class={match.outcome}>{labels[match.outcome]}</b>
				<span class="change">{match.delta == null ? '–' : (match.delta>0?'+':'')+match.delta}</span>
			</div>
		{:else}
			<p>Még nincs befejezett mérkőzés.</p>
		{/each}
	</section>
{/snippet}

<main>
	{#if auth.loading}
		<p>Profil betöltése…</p>
	{:else if !auth.authenticated}
		<h1>Profil</h1>
		<p>{auth.error || 'Jelentkezz be a profil megtekintéséhez.'}</p>
		<button onclick={auth.login}>Bejelentkezés</button>
	{:else if player}
		{#key username}
			{#await player}
				<p>Profil betöltése…</p>
			{:then data}
				<header>
					<img width="66" height="66" src="/images/default-avatar.png" alt="" />
					<div><small>JÁTÉKOS</small><h1>{username}</h1></div>
					{#if profile.error && !profile.data}
						<button onclick={refreshProfile}>Saját profil újratöltése</button>
					{:else if friends.error}
						<button onclick={friends.load}>Barátlista újratöltése</button>
					{:else if friends.names.includes(username)}
						<a class="friend" href="/friends">✓ Barátok</a>
					{:else if friends.outgoing.some(r => r.recipient === username)}
						<span class="friend">Kérelem elküldve</span>
					{:else if friends.incoming.some(r => r.sender === username)}
						<a class="friend" href="/friends">Kérelem elbírálása</a>
					{:else}
						<button disabled={friends.loading || friends.saving || !profile.data}
							onclick={() => friends.send(username)}>
							{friends.saving ? 'Küldés…' : 'Barátkérelem küldése'}
						</button>
					{/if}
				</header>
				{#if friends.error}<p role="alert">{friends.error}</p>{/if}
				{@render statistics(data)}
			{:catch error}
				<h1>{username}</h1>
				<p role="alert">{error instanceof Error ? error.message : 'Nem sikerült betölteni a profilt.'}</p>
				<a href="/friends">Barátok</a> <button onclick={() => retry++}>Újra</button>
			{/await}
		{/key}
	{:else}
		<header>
			<img width="66" height="66" src="/images/default-avatar.png" alt="" />
			<div><small>SAJÁT PROFIL</small><h1>{auth.username}</h1></div>
		</header>
		{#if profile.error}
			<p role="alert">Nem sikerült frissíteni a profilt. <button onclick={refreshProfile}>Újra</button></p>
		{:else if !profile.data}
			<p>Profil betöltése…</p>
		{/if}
		{#if profile.data}{@render statistics(profile.data)}{/if}
	{/if}
</main>

<style>
	main { max-width:940px; margin:auto; padding:clamp(16px,5vw,58px) clamp(12px,4vw,36px); font-variant-numeric:tabular-nums }
	header,h2,.summary { display:flex; align-items:center; gap:16px }
	header { margin-bottom:28px }
	header div { min-width:0 }
	img { clip-path:circle(41%) }
	small { color:#c69a75; font-size:10px; font-weight:700; letter-spacing:.15em }
	h1,h2 { margin:0; font-size:clamp(20px,3vw,30px); overflow-wrap:anywhere }
	a { color:var(--color-leaf-300); text-decoration:none }
	a:hover { text-decoration:underline }
	.friend { margin-left:auto; white-space:nowrap }
	button:disabled { opacity:.6; cursor:default }
	button { margin-left:auto; background:#825635; color:#fff5e9; border:1px solid #977254; padding:12px 16px; border-radius:8px; text-decoration:none; white-space:nowrap; font-size:14px; cursor:pointer }
	button:hover { background:#996844 }
	.ratings { display:grid; grid-template-columns:repeat(3,1fr); gap:12px }
	article,section { background:#181d19; border:1px solid #30372f; border-radius:12px; padding:22px }
	article { color:#c2cbbf; font-size:14px }
	article :global(svg) { height:auto; width:20px; vertical-align:middle; color:#dbaa80; margin-right:5px }
	strong { font-size:30px; color:#f8f2e7; display:block; margin-top:10px }
	section { margin-top:16px }
	h2 { font-size:18px; margin-bottom:18px; justify-content:space-between }
	h2 span,time,p,.change { color:#a0ada0; font-size:14px; font-weight:400 }
	.bar { display:flex; height:8px; border-radius:6px; overflow:hidden; background:#343d34; margin-bottom:14px }
	.win { color:#aaca85 }
	.draw { color:#c7c9bd }
	.loss { color:#eb9e86 }
	.bar div { background:currentColor }
	.summary { font-size:14px; justify-content:space-between }
	.row { border-top:1px solid #30372f; display:grid; grid-template-columns:1fr 140px 56px 86px 40px; align-items:center; padding:15px 0; font-size:14px; gap:8px }
	.row:last-child { padding-bottom:0 }
	.opponent { overflow-wrap:anywhere }
	i { display:inline-block; width:12px; height:12px; background:#101311; border:1px solid #84887d; border-radius:3px; margin-right:6px }
	.white { background:#f4e9d7 }
	.change { text-align:right }
	@media(max-width:680px), (min-width:851px) and (max-width:1000px) {
		header { gap:8px; flex-wrap:wrap; margin-bottom:16px }
		img { width:44px; height:44px }
		button { font-size:12px; padding:12px 9px }
		.ratings { gap:6px }
		article { padding:14px 4px; text-align:center; font-size:12px }
		strong { font-size:23px }
		article :global(svg) { height:auto; width:16px; margin-right:2px }
		section { padding:14px }
		.summary { font-size:12px; gap:6px }
		.summary b { display:block; margin-top:4px; font-size:17px }
		.row { grid-template-columns:1fr auto auto; font-size:13px }
		time { grid-column:1; grid-row:2; font-size:12px }
		.row b { grid-column:2/4; grid-row:1; text-align:right }
	}
</style>
