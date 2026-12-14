# Agentic SDLC Capstone (GitHub Copilot)

Jira stories (project ECART) drive the pipeline. Each story gets its own folder
in `docs/stories/<JIRA-KEY>/`, and the agreed requirements are also published
back to the Jira story as a comment.

## Setup

### 1. Enable API token auth for the Atlassian MCP server (org admin, one-time)
By default the Atlassian MCP server only accepts OAuth logins, which each person
and each tool (Copilot, Claude Code, ...) must redo individually. To use one
shared static token instead:
1. Go to **[admin.atlassian.com](https://admin.atlassian.com)** → select your organization.
2. Go to **Connectors → Atlassian MCP server → Authentication** tab.
3. Turn on **Allow API token authentication**.

(Skip this if it's already on — check the toggle first.)

### 2. Create an API token with the right scopes
1. Open **[this pre-filled link](https://id.atlassian.com/manage-profile/security/api-tokens?autofillToken&expiryDays=max&appId=mcp-v2&selectedScopes=all)**.
   It should jump straight to **Create token** with app **Atlassian MCP** and all
   `*:agent-interface` scopes (Jira, Confluence, etc.) already selected.
2. If it instead lands on a blank **Create API token** screen with no scopes,
   step 1 above hasn't been enabled/propagated yet — wait a minute and retry, or
   create one manually: **Create API token with scopes → select app Jira →
   search `agent-interface`** and tick `read:jira:agent-interface`,
   `write:jira:agent-interface`, `search:jira:agent-interface`.
3. Click **Create token** and copy it immediately — it's shown only once.

### 3. Convert the token into a Basic-auth header
The MCP server expects `email:token`, base64-encoded, as HTTP Basic auth.
Run (Git Bash):
```bash
printf '%s' "your-atlassian-email:YOUR_API_TOKEN" | base64 -w0
```
This is **encoding, not encryption** — anyone can reverse it (`base64 -d`) back
to your plain email and token, so treat the resulting string as the secret
itself, not as something safe to share or commit.

### 4. Wire it into `.vscode/mcp.json`
```jsonc
"atlassian": {
  "type": "http",
  "url": "https://mcp.atlassian.com/v2/mcp",
  "headers": {
    "Authorization": "Basic <paste the base64 output from step 3 here>"
  }
}
```
`.vscode/mcp.json` is already in `.gitignore` — **never commit it** once the
header is filled in.

### 5. Start the connector
1. In VS Code's MCP servers panel, click **Start** (or **Restart**) above `atlassian`.
2. In Copilot Chat use **Agent** mode. The same static-token config works for
   both GitHub Copilot and Claude Code — no per-tool or per-session login.

### Teammates
Each teammate repeats steps 2–5 with **their own** token (step 1 is org-wide,
done once). `mcp.json` with a filled-in header must never be shared or
committed — it's equivalent to a live password. Only the empty-header file
shape, or this README's instructions, should be shared.

## Shared architecture overview
[`docs/architecture-overview.md`](docs/architecture-overview.md) describes the
whole ECART app once: tech stack, frontend, backend services (CartService,
ProductService, InventoryService, OrderService), the existing cart REST APIs,
the data model, cross-cutting concerns, the database connection and a component
diagram. The stack is set: React, Spring Boot (Java 17) and MySQL 8 with Spring
Data JPA, MySQL Connector/J and Flyway. The database password is read from the
`DB_PASSWORD` environment variable and is never stored in the repo.

Steps 2-4 read this file first. Each story's `architecture.md` describes only
that story's change (components touched, APIs added or changed, data changes,
sequence diagram, FR/NFR coverage) and lists any proposed change to the overview
separately.

## Steps

Select the matching **ECART** agent in the Copilot Agent picker, then provide
the Jira key (for example, `ECART-2`). Each agent confirms the key before it
starts. The workspace agents are defined in `.github/agents/`.

| Step | Agent | Output |
| --- | --- | --- |
| 1 Requirements | ECART Requirements | docs/stories/KEY/requirements.md + Jira comment |
| 2 Architecture | ECART Architecture | docs/stories/KEY/architecture.md (the story's change against docs/architecture-overview.md) |
| 3 Design review | ECART Design Review | docs/stories/KEY/design-review.md |
| 4 Implementation plan | ECART Implementation Plan | docs/stories/KEY/impl-plan.md |
| 5 Implementation | ECART Implementation | Implementation and tests from impl-plan.md |
| 6 Code review | ECART Code Review | docs/stories/KEY/review-notes.md |
| 7 Verification | ECART Verification | docs/stories/KEY/verify-notes.md |
| 8 Pull request | ECART PR Description | PR description |

Commit after each step, e.g. `git commit -m "ECART-2: Step 1 requirements"`.
