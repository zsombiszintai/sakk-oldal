<script lang="ts">
    import { onMount } from 'svelte';
    import { Chess } from 'chess.js';
    import Piece from '../game/Piece.svelte';
    import { api } from './archive';
    let { id }:{id:number} = $props();
    type Replay = {white:string; black:string; initialFen:string; moves:{san:string;fenAfter:string}[]};
    type Note = {id:number; body:string; ply:number|null};
    let game = $state<Replay>();
    let notes = $state<Note[]>([]);
    let ply = $state(0);
    let body = $state('');
    let attach = $state(false);
    let editing = $state<Note>();
    let error = $state(false);
    let busy = $state(false);
    let board = $derived(game ? new Chess(ply ? game.moves[ply-1].fenAfter : game.initialFen).board().flat() : []);
    function reset() {
        editing = undefined;
        body = '';
        attach = false;
    }
    async function refresh(action?:'save'|'delete', note?:Note) {
        busy = true;
        error = false;
        try {
            const path = 'games/'+id;
            if (!game) game = await api<Replay>(path);
            if (action==='delete' && note) {
                await api('notes/'+note.id,'DELETE');
                if (editing?.id===note.id) reset();
            }
            if (action==='save') {
                if (editing) await api('notes/'+editing.id,'PUT',{body});
                else await api('notes?gameId='+id,'POST',{body,ply:attach && ply ? ply:null});
                reset();
            }
            notes = await api<Note[]>('notes?gameId='+id);
        } catch { error = true; }
        finally { busy = false; }
    }
    onMount(()=>{void refresh()});
</script>

{#if error}<p role="alert">Sikertelen kérés. <button onclick={()=>refresh()}>Újratöltés</button></p>{/if}
{#if game}
    <div class="review">
        <div>
            <strong>{game.white} – {game.black}</strong>
            <div class="board">
                {#each board as square,i}
                    <div class:dark={(i+Math.floor(i/8))%2===1}>
                        {#if square}<Piece piece={square.type} white={square.color==='w'}/>{/if}
                    </div>
                {/each}
            </div>
            <div class="buttons">
                <button aria-label="Kezdés" disabled={!ply} onclick={()=>ply=0}>⇤</button>
                <button aria-label="Vissza" disabled={!ply} onclick={()=>ply--}>←</button>
                <span>{ply}/{game.moves.length} {game.moves[ply-1]?.san ?? ''}</span>
                <button aria-label="Előre" disabled={ply===game.moves.length} onclick={()=>ply++}>→</button>
                <button aria-label="Vége" disabled={ply===game.moves.length} onclick={()=>ply=game!.moves.length}>⇥</button>
            </div>
        </div>
        <div>
            <strong>Privát jegyzeteim</strong>
            <textarea aria-label="Jegyzet" disabled={busy} maxlength="1000" rows="3" placeholder="Mit lépnél másképp?" bind:value={body}></textarea>
            {#if !editing && ply}
                <label><input type="checkbox" bind:checked={attach}/> Ehhez a lépéshez ({game.moves[ply-1].san})</label>
            {/if}
            <div class="buttons">
                <button disabled={busy || !body.trim()} onclick={()=>refresh('save')}>{editing?'Mentés':'Hozzáadás'}</button>
                {#if editing}<button onclick={reset}>Mégse</button>{/if}
            </div>
            {#each notes as note}
                <article>
                    {#if note.ply}
                        <button onclick={()=>ply=note.ply!}>{Math.ceil(note.ply/2)}{note.ply%2?'.':'…'} {game.moves[note.ply-1]?.san}</button>
                    {/if}
                    <p>{note.body}</p>
                    <button disabled={busy} onclick={()=>{editing=note;body=note.body}}>Szerkesztés</button>
                    <button disabled={busy} onclick={()=>refresh('delete',note)}>Törlés</button>
                </article>
            {/each}
        </div>
    </div>
{:else if busy}<p>Betöltés…</p>{/if}
<style>
    .review {display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,260px),1fr));gap:20px;font-size:14px;overflow-wrap:anywhere;padding:12px 0}
    .board {display:grid;grid-template-columns:repeat(8,1fr);margin:12px 0;background:#eddcc1;border-radius:6px;overflow:hidden}
    .board div {aspect-ratio:1}
    .board :global(svg) {display:block;width:100%;height:100%}
    .dark {background:#8c674d}
    textarea {width:100%;margin:12px 0;resize:vertical}
    .buttons {display:flex;align-items:center;gap:6px;margin:10px 0;flex-wrap:wrap}
    span {flex:1;text-align:center}
    article {padding:12px 0;border-top:1px solid #394639}
    p {white-space:pre-wrap}
</style>
