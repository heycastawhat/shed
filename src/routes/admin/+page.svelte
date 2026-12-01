<script lang="ts">
	import { enhance } from '$app/forms';
	import { page } from '$app/state';
	import { ago } from '#lib/time.js';

	let { data, form } = $props();
</script>

<svelte:head><title>Admin</title></svelte:head>

<h1>Admin</h1>
<p class="muted">{data.counts.repos} repos · {data.counts.runs} CI runs</p>

<section class="settings-card">
	<h2>Runners</h2>
	<p class="muted">Runners registered here take jobs from every repo. Repo admins can also register runners for one repo in its settings.</p>
	<form method="POST" action="?/token" use:enhance>
		<button>Make a registration token</button>
	</form>
	{#if form?.token}
		<pre class="cmd">forgejo-runner register --no-interactive --instance {page.url.origin} --token {form.token} --name &lt;name&gt; --labels docker:docker://node:20-bookworm</pre>
	{/if}
	{#if form?.error}<p class="error" role="alert">{form.error}</p>{/if}
	{#if data.runners.length}
		<ul class="settings-list">
			{#each data.runners as r (r.id)}
				<li>
					<div>
						<strong>{r.name}</strong> <span class="dot" class:on={r.online}></span><span class="muted small">{r.online ? 'online' : r.last_online ? `last seen ${ago(r.last_online)}` : 'never seen'}</span>
						<div class="muted small">{r.labels.join(', ') || 'no labels'} · {r.version} · {r.scope === 'global' ? 'every repo' : 'one repo'}</div>
					</div>
					<form method="POST" action="?/removeRunner" use:enhance onsubmit={(e) => confirm(`Remove ${r.name}?`) || e.preventDefault()}>
						<input type="hidden" name="id" value={r.id} />
						<button>Remove</button>
					</form>
				</li>
			{/each}
		</ul>
	{:else}
		<p class="muted">No runners yet.</p>
	{/if}
</section>

<section class="settings-card">
	<h2>People</h2>
	<p class="muted">
		Add someone by their username at your sign-in provider (and their email, if their username might differ). Their account exists straight away, so you can add
		them to repos before they first sign in. Anyone in <code>SHED_ALLOWED_USERS</code> can always sign in.
	</p>
	<form class="invite" method="POST" action="?/invite" use:enhance>
		<input name="login" placeholder="Username" value={form?.login ?? ''} required autocomplete="off" aria-label="Username" />
		<input name="email" type="email" placeholder="Email (optional)" value={form?.email ?? ''} autocomplete="off" aria-label="Email" />
		<button class="primary">Add</button>
	</form>
	{#if form?.inviteError}<p class="error" role="alert">{form.inviteError}</p>{/if}
	{#if form?.invited}<p class="muted" role="status">Added {form.invited}. They can sign in now.</p>{/if}
	<ul class="settings-list">
		{#each data.users as u (u.id)}
			<li>
				<div>
					<a href="/{u.login}"><strong>{u.login}</strong></a>
					{#if u.name}<span class="muted">{u.name}</span>{/if}
					<div class="muted small">{u.kind === 'org' ? 'organization' : u.oidc_sub ? 'signed in' : u.invited ? 'added, not signed in yet' : 'imported, not signed in yet'}{u.email && u.kind === 'user' ? ` · ${u.email}` : ''} · since {new Date(u.created_at).toLocaleDateString('en-NZ')}</div>
				</div>
				{#if u.kind === 'user'}
					<div class="actions">
						<form method="POST" action="?/admin" use:enhance>
							<input type="hidden" name="id" value={u.id} />
							{#if !u.admin}<input type="hidden" name="on" value="1" />{/if}
							<button disabled={u.id === page.data.user?.id}>{u.admin ? 'Remove admin' : 'Make admin'}</button>
						</form>
						{#if u.invited && u.id !== page.data.user?.id}
							<form method="POST" action="?/uninvite" use:enhance onsubmit={(e) => confirm(`Stop ${u.login} signing in? This also signs them out and deletes their tokens.`) || e.preventDefault()}>
								<input type="hidden" name="id" value={u.id} />
								<button>Remove access</button>
							</form>
						{/if}
					</div>
				{/if}
			</li>
		{/each}
	</ul>
</section>

<style>
	.cmd {
		margin: 0;
		padding: 0.75rem 1rem;
		border-radius: var(--radius);
		background: var(--bg);
		white-space: pre-wrap;
		word-break: break-all;
		font-size: 0.85rem;
	}
	.settings-list li > div {
		display: block;
	}
	form:has(> button:only-child) {
		justify-self: start;
	}
	.dot {
		display: inline-block;
		width: 0.5rem;
		height: 0.5rem;
		border-radius: 50%;
		margin: 0 0.3rem 0 0.4rem;
		background: var(--muted);
	}
	.dot.on {
		background: var(--add-fg);
	}
	.error {
		color: var(--del-fg);
	}
	.invite {
		display: flex;
		flex-wrap: wrap;
		gap: 0.5rem;
		margin-bottom: 1rem;
	}
	.invite input {
		flex: 1 1 12rem;
		min-width: 0;
		font: inherit;
		padding: 0.4rem 0.75rem;
		border: 1px solid var(--border);
		background: var(--bg);
		color: var(--fg);
	}
	.settings-list li {
		flex-wrap: wrap;
	}
	.settings-list li > .actions {
		display: flex;
		gap: 0.5rem;
		flex-wrap: wrap;
		justify-content: flex-end;
	}
</style>
