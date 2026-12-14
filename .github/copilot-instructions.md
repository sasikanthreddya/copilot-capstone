# Project instructions for GitHub Copilot

This repo is a GitHub Copilot capstone: an Agentic SDLC pipeline.
Jira (project key ECART) holds the user stories. Copilot reaches Jira through
the `atlassian` MCP server in .vscode/mcp.json.

## Shared architecture overview
`docs/architecture-overview.md` describes the whole ECART app once: tech stack,
frontend, backend services, existing REST APIs, data model, cross-cutting
concerns and a component diagram. Steps 2-4 read it first and stay consistent
with it. A story's architecture.md describes only that story's change against
the overview; it never defines a new architecture. Changes a story needs in the
overview are listed under "Proposed changes to the architecture overview" in
that story's architecture.md and applied to the overview only after approval.

## One folder per story
Every SDLC artifact for a story lives in `docs/stories/<JIRA-KEY>/`:
- requirements.md   (Step 1)
- architecture.md   (Step 2)
- design-review.md  (Step 3)
- impl-plan.md      (Step 4)
Never put one story's content in another story's folder.

## Rules for every step
- Always ask for, or confirm, the Jira issue key first.
- Read the earlier step's file from that story's folder before you start.
- Never invent requirements. If something is unclear, ask the user.
- Number requirements (FR-1, NFR-1) and refer to those numbers in later steps,
  code comments, tests and the PR.
- Show the file to the user and wait for approval before finishing.
- Never print, log or commit secrets such as tokens.
- Put the Jira key in commit messages and PR titles, e.g. "ECART-2: ...".
