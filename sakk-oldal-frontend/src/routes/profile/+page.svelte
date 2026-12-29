<script lang="ts">
	import { auth } from '#lib/auth.svelte.js';
	import { profile, categories, refreshProfile, type Category } from '#lib/profile.svelte.js';
	const labels = { win:'Győzelem', draw:'Döntetlen', loss:'Vereség' };
	const data = $derived(profile.data);
	const total = $derived(data ? Object.values(data.totals).reduce((a,b) => a+b,0) : 0);
	const date = new Intl.DateTimeFormat('hu-HU',{month:'short',day:'numeric',hour:'2-digit',minute:'2-digit'});
</script>

<svelte:head><title>Profil · Sakk</title></svelte:head>

<main>
	{#if auth.loading}
		<p>Profil betöltése…</p>
	{:else if !auth.authenticated}
		<h1>Saját profil</h1>
		<p>{auth.error || 'Jelentkezz be a statisztikák és a korábbi partik megtekintéséhez.'}</p>
		<button onclick={auth.login}>Bejelentkezés</button>
	{:else}
		<header>
			<img width="66" height="66" src="/images/default-avatar.png" alt="" />
			<div><small>SAJÁT PROFIL</small>
				<h1>{auth.username}{#if data} <span title="Blitz">&nbsp;({data.ratings.BLITZ})</span>{/if}</h1>
			</div>
			<a href="/game">Játék indítása</a>
		</header>
		{#if profile.error}
			<p role="alert">Nem sikerült frissíteni a profilt. <button onclick={refreshProfile}>Újra</button></p>
		{:else if !data}
			<p>Profil betöltése…</p>
		{/if}
		{#if data}
			<div class="ratings">
				{#each Object.entries(categories) as [key,label]}
					<article>
						<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round" stroke-linecap="round" aria-hidden="true">
							{#if key==='BLITZ'}<path d="M14 2 4 14h7l-1 8 10-13h-7z"/>
							{:else if key==='BULLET'}<path d="M4 13 14 3h7v7L11 20zM8 9l7 7M3 19l-1 1m5 0-2 2"/>
							{:else}<circle cx="12" cy="12" r="9"/><path d="M12 6v6l4 2"/>{/if}
						</svg>
						{label}
						<strong>{data.ratings[key as Category]}</strong>
					</article>
				{/each}
			</div>
			<section>
				<h2>Eredmények <span>{total} parti</span></h2>
				<div class="bar" aria-hidden="true">
					{#each Object.entries(data.totals) as [key,n]}
						<div class={key} style:width={total ? n/total*100+'%' : '0'}></div>
					{/each}
				</div>
				<div class="summary">
					{#each Object.entries(labels) as [key,label]}
						<div class={key}>{label} <b>{data.totals[key as keyof typeof labels]}</b></div>
					{/each}
				</div>
			</section>
			<section>
				<h2>Legutóbbi partik</h2>
				{#each data.recent as match}
					<div class="row">
						<div class="opponent">
							<i class:white={match.white} title={match.white?'Világossal':'Sötéttel'}></i>
							{match.opponent}{match.opponentRating != null ? ' ('+match.opponentRating+')' : ''}
						</div>
						<time datetime={match.date}>{date.format(new Date(match.date))}</time>
						<span>{match.control}</span>
						<b class={match.outcome}>{labels[match.outcome]}</b>
						<span class="change">{match.delta == null ? '–' : (match.delta>0?'+':'')+match.delta}</span>
					</div>
				{:else}
					<p>Az első befejezett partid itt fog megjelenni.</p>
				{/each}
			</section>
		{/if}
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
	h1 span { color:#d5b294; font-weight:400 }
	a,button { margin-left:auto; background:#825635; color:#fff5e9; border:1px solid #977254; padding:12px 16px; border-radius:8px; text-decoration:none; white-space:nowrap; font-size:14px; cursor:pointer }
	a:hover,button:hover { background:#996844 }
	.ratings { display:grid; grid-template-columns:repeat(3,1fr); gap:12px }
	article,section { background:#181d19; border:1px solid #30372f; border-radius:12px; padding:22px }
	article { color:#c2cbbf; font-size:14px }
	svg { width:20px; vertical-align:middle; color:#dbaa80; margin-right:5px }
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
		a { font-size:12px; padding:12px 9px }
		.ratings { gap:6px }
		article { padding:14px 4px; text-align:center; font-size:12px }
		strong { font-size:23px }
		svg { width:16px; margin-right:2px }
		section { padding:14px }
		.summary { font-size:12px; gap:6px }
		.summary b { display:block; margin-top:4px; font-size:17px }
		.row { grid-template-columns:1fr auto auto; font-size:13px }
		time { grid-column:1; grid-row:2; font-size:12px }
		.row b { grid-column:2/4; grid-row:1; text-align:right }
	}
</style>
