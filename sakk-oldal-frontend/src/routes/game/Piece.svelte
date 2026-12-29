<script lang="ts">
	import type { PieceSymbol } from 'chess.js';
	let { piece, white }: { piece: PieceSymbol; white: boolean } = $props();
</script>

<svg viewBox="0 0 64 64" aria-hidden="true" fill={white ? '#fffaf0' : '#282220'}
	stroke={white ? '#392c23' : '#130f0d'} stroke-width="2.2" stroke-linejoin="round" stroke-linecap="round">
	{#if piece === 'p'}
		<path d="M19 48Q26 42 27 33A10 10 0 1 1 37 33Q38 42 45 48Z"/>
	{:else if piece === 'r'}
		<path d="M17 48L21 42V26L15 21V10H22V16H28V10H36V16H42V10H49V21L43 26V42L47 48Z"/>
		<path d="M21 25H43M21 42H43" stroke={white ? '#392c23' : '#cbb89f'}/>
	{:else if piece === 'n'}
		<path d="M16 49C15 40 30 35 31 25L23 31L16 36L10 30L21 15L26 13L25 6L34 11C49 13 54 32 48 49Z"/>
		<path d="M34 16Q47 23 43 41M21 22L24 21M14 30L15 29" fill="none" stroke={white ? '#392c23' : '#f2dfc2'}/>
	{:else if piece === 'b'}
		<circle cx="32" cy="9" r="4"/>
		<path d="M14 48Q24 44 24 38C11 29 25 17 32 12C39 17 53 29 40 38Q40 44 50 48Z"/>
		<path d="M37 19L29 29M24 38H40" stroke={white ? '#392c23' : '#f2dfc2'}/>
	{:else if piece === 'q'}
		<path d="M17 48L20 40L10 19L23 29L21 13L30 26L32 10L35 26L43 13L41 29L54 19L44 40L47 48Z"/>
		{#each [[10,18],[21,12],[32,9],[43,12],[54,18]] as point}
			<circle cx={point[0]} cy={point[1]} r="3.3"/>
		{/each}
		<path d="M20 40Q32 37 44 40" fill="none" stroke={white ? '#392c23' : '#f2dfc2'}/>
	{:else}
		<path d="M29 19V13H24V8H29V4H35V8H40V13H35V19Z"/>
		<path d="M17 48L20 40C1 20 20 14 27 24Q32 10 37 24C44 14 63 20 44 40L47 48Z"/>
		<path d="M20 40Q32 36 44 40M27 24L32 34L37 24" fill="none" stroke={white ? '#392c23' : '#f2dfc2'}/>
	{/if}
	<path d={piece === 'p' ? 'M19 48H45L49 55H15Z' : 'M16 48H48Q53 49 53 56H11Q11 49 16 48Z'}/>
</svg>

<style>
	svg { display:block; width:100%; height:100%; pointer-events:none; filter:drop-shadow(0 1px 1px #0003) }
</style>
