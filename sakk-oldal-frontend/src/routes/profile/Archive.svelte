<script lang="ts">
    import StarOutline from 'flowbite-svelte-icons/StarOutline.svelte';
    import StarSolid from 'flowbite-svelte-icons/StarSolid.svelte';
    import { onMount } from 'svelte';
    import { categories, type Category, type Outcome } from './profile.svelte.js';
    import { api } from './archive';
    import Review from './Review.svelte';

    type Stats = { whiteWinRate:number|null; blackWinRate:number|null; longestWinStreak:number;
        peakRating:number|null; history:Partial<Record<Category,number[]>> };
    type Match = { id:number; finishedAt:string; opponent:string; white:boolean; initialTimeMs:number;
        incrementMs:number; outcome:Outcome; favorite:boolean };
    type Games = { content:Match[]; totalElements:number; page:number; size:number };
    const labels = {win:'Győzelem',loss:'Vereség',draw:'Döntetlen'};
    const date = new Intl.DateTimeFormat('hu-HU',{dateStyle:'short',timeStyle:'short',timeZone:'Europe/Budapest'});
    let stats = $state<Stats>();
    let statsError = $state(false);
    let category = $state<Category>('BLITZ');
    let points = $derived(stats?.history[category] ?? []);
    let min = $derived(points.reduce((a,b)=>Math.min(a,b),Infinity));
    let max = $derived(points.reduce((a,b)=>Math.max(a,b),-Infinity));
    let games = $state<Games>();
    let busy = $state(false);
    let error = $state(false);
    let favourites = $state(false);
    let selected = $state<number>();
    let filters = new URLSearchParams();

    async function statistics() {
        statsError = false;
        try {
            stats = await api<Stats>('statistics');
            category = Object.keys(stats.history)[0] as Category || 'BLITZ';
        } catch { statsError = true; }
    }

    async function load(page=0, toggle?:Match) {
        busy = true;
        error = false;
        try {
            if (toggle) {
                await api('favourites/'+toggle.id,toggle.favorite?'DELETE':'POST');
                if (favourites && games?.content.length === 1 && page) page--;
            } else selected = undefined;
            filters.set('page',String(page));
            const data = await api<Games>((favourites?'favourites':'games')+'?'+filters);
            games = data;
            if (!data.content.some(g=>g.id===selected)) selected = undefined;
        } catch { error = true; }
        finally { busy = false; }
    }

    onMount(()=>{ void statistics(); void load(); });
</script>

<section>
    <h2>Teljesítmény</h2>
    {#if stats}
        <div class="metrics">
            <div>Győzelem világossal<b>{stats.whiteWinRate == null?'–':stats.whiteWinRate+'%'}</b></div>
            <div>Győzelem sötéttel<b>{stats.blackWinRate == null?'–':stats.blackWinRate+'%'}</b></div>
            <div>Legjobb győzelmi sorozat<b>{stats.longestWinStreak}</b></div>
            <div>Legmagasabb Élő<b>{stats.peakRating ?? '–'}</b></div>
        </div>
        <div class="line"><h3>Élő-pontszám</h3>
            <select aria-label="Kategória" bind:value={category}>
                {#each Object.entries(categories) as [key,label]}<option value={key}>{label}</option>{/each}
            </select>
        </div>
        {#if points.length}
            <div class="line"><span>Kezdőérték {points[0]}</span><span>Csúcs {max}</span><span>Jelenleg {points.at(-1)}</span></div>
            <svg viewBox="0 0 640 128" role="img" aria-label={categories[category]+' Élő-pontszám alakulása'}>
                {#each [12,64,116] as y}<path d={'M6 '+y+'H634'} stroke="#394639" />{/each}
                <polyline fill="none" stroke="#aaca85" stroke-width="3" stroke-linejoin="round"
                    points={points.map((p,i)=>(6+i*628/(points.length-1))+','+(max===min?64:116-104*(p-min)/(max-min))).join(' ')}/>
                {#each points as p,i}
                    <circle cx={6+i*628/(points.length-1)} cy={max===min?64:116-104*(p-min)/(max-min)}
                        r={points.length>80?1:4} fill="#d9eac5"><title>{i}. parti után · {p}</title></circle>
                {/each}
            </svg>
            <div class="line"><span>Minimum {min}</span><span>{points.length-1} értékelt parti</span></div>
        {:else}<p>Ebben a kategóriában még nincs értékelt mérkőzésed.</p>{/if}
    {:else if statsError}<button onclick={statistics}>Statisztika újratöltése</button>
    {:else}<p>Betöltés…</p>{/if}
</section>

<section>
    <div class="line"><h2>Játszmáim</h2>
        <button aria-pressed={favourites} disabled={busy} onclick={()=>{favourites=!favourites; void load()}}><StarSolid class="inline-block size-4" /> Kedvencek</button>
    </div>
    <form onsubmit={e=>{
        e.preventDefault();
        filters = new URLSearchParams();
        new FormData(e.currentTarget).forEach((value,key)=>{if(value) filters.set(key,String(value))});
        void load();
    }}>
        <label>Ellenfél<input name="opponent" placeholder="Játékosnév" /></label>
        <label>Időkontroll<input name="control" pattern={'[0-9]{1,5}[+][0-9]{1,5}'} placeholder="pl. 5+0" /></label>
        <label>Eredmény<select name="result"><option value="">Mind</option>
            {#each Object.entries(labels) as [key,label]}<option value={key}>{label}</option>{/each}
        </select></label>
        <label>Ettől<input type="date" name="from" /></label>
        <label>Eddig<input type="date" name="to" /></label>
        <button disabled={busy}>Szűrés</button>
        <button type="reset" disabled={busy} onclick={()=>{filters=new URLSearchParams(); void load()}}>Alaphelyzet</button>
    </form>
    {#if error}<p role="alert">Sikertelen kérés. Ellenőrizd a szűrőket, majd próbáld újra.</p>
    {:else if busy && !games}<p>Betöltés…</p>{/if}
    {#if games && !error}
        {#each games.content as g (g.id)}
            <div class="row">
                <button class="match" aria-expanded={selected===g.id} onclick={()=>selected=selected===g.id?undefined:g.id}>
                    <strong>{g.white?'♔':'♚'} {g.opponent}</strong>
                    <time>{date.format(new Date(g.finishedAt))}</time>
                    <span>{g.initialTimeMs/60000}+{g.incrementMs/1000}</span>
                    <span class={g.outcome}>{labels[g.outcome]}</span>
                </button>
                <button class="star" disabled={busy} aria-label="Kedvenc" aria-pressed={g.favorite}
                    onclick={()=>load(games?.page,g)}>{#if g.favorite}<StarSolid class="size-5" />{:else}<StarOutline class="size-5" />{/if}</button>
            </div>
            {#if selected===g.id}<Review id={g.id} />{/if}
        {:else}<p>Nincs ilyen játszma.</p>{/each}
        {#if games.totalElements>games.size}
            <div class="line">
                <button disabled={busy || !games.page} onclick={()=>load(games!.page-1)}>Előző</button>
                {games.page+1} / {Math.ceil(games.totalElements/games.size)}
                <button disabled={busy || (games.page+1)*games.size>=games.totalElements} onclick={()=>load(games!.page+1)}>Következő</button>
            </div>
        {/if}
    {/if}
</section>

<style>
    section {margin-top:16px;background:#181d19;border:1px solid #30372f;border-radius:12px;padding:clamp(12px,3vw,22px);color-scheme:dark}
    h2,h3 {font-size:18px;margin:0}
    .metrics,form {display:grid;grid-template-columns:repeat(auto-fit,minmax(min(150px,100%),1fr));gap:12px;margin:20px 0;align-items:end}
    .metrics,form,.line,time,p {color:#b4c1b2;font-size:14px}
    h2,h3,b {color:#f8f2e7}
    b {display:block;font-size:23px;margin-top:6px}
    .line,.row {display:flex;align-items:center;justify-content:space-between;gap:8px;margin:12px 0;flex-wrap:wrap}
    section :global(:is(button,input,select,textarea)) {background:#262e27;color:#f8f2e7;border:1px solid #485447;border-radius:7px;padding:9px;font:inherit;box-sizing:border-box}
    form input,form select {width:100%;margin-top:5px}
    section :global(button) {cursor:pointer}
    section :global(button:hover),button[aria-pressed=true] {background:#405139;color:#ffda8b}
    section :global(button:disabled) {opacity:.5;cursor:default}
    .row {border-top:1px solid #343d34;padding-top:8px}
    button.match {display:grid;grid-template-columns:1fr 145px 60px 86px;gap:8px;text-align:left;align-items:center;flex:1;background:none;border:none;overflow-wrap:anywhere;font-size:14px}
    button.star {font-size:20px;color:#edc581;padding:5px 10px}
    .win {color:#aaca85}.loss {color:#eb9e86}
    svg {display:block;width:100%}
    @media(max-width:800px){button.match{grid-template-columns:1fr auto} time{grid-row:2;font-size:12px}}
</style>
