---
mode: agent
description: Step 4 - Dependency-ordered implementation plan
tools: ['editFiles', 'codebase']
---
Jira issue: ${input:issueKey}

Read `docs/architecture-overview.md` first, then
`docs/stories/${input:issueKey}/architecture.md` and `design-review.md`.

Before planning, check that architecture.md and design-review.md are consistent
with the overview (same components, services, APIs, data model and
cross-cutting rules). Tell me about any mismatch and wait for my decision before
continuing.

Write `docs/stories/${input:issueKey}/impl-plan.md` with:
- A numbered task list ordered by dependency (T1, T2, ...)
- For each task: description, files to create or change (in the components named
  in the overview), FR/NFR numbers covered, depends on, and a size estimate (S/M/L)
- A task for each approved item under "Proposed changes to the architecture
  overview", including updating `docs/architecture-overview.md` itself
- A "Blocked tasks" section: tasks that cannot start until another finishes, and why
- A Mermaid graph of the task dependencies

Show me the file and wait for my approval.
