---
mode: agent
description: Step 3 - Senior design review of a story's architecture.md
tools: ['editFiles', 'codebase']
---
Jira issue: ${input:issueKey}

Act as a senior reviewer. Read `docs/architecture-overview.md` first, then
`docs/stories/${input:issueKey}/requirements.md` and
`docs/stories/${input:issueKey}/architecture.md`.

1. List risks and gaps under: requirement coverage, security, error handling,
   scalability, testability, dependencies, and **consistency with the
   architecture overview**. For consistency, check that architecture.md:
   - uses the components, services, APIs and data model named in the overview,
     and does not introduce a new architecture or tech stack for the story;
   - follows the overview's error format, auth, guest-cart and logging rules;
   - lists every new or changed API, table or component under "Proposed changes
     to the architecture overview".
2. Rate each finding High, Medium or Low, with a recommended fix.
3. Ask me to accept or reject each High and Medium finding.
4. Write `docs/stories/${input:issueKey}/design-review.md` with the findings,
   my decisions and the agreed design decisions.
5. Update architecture.md for every accepted finding, and list what changed.
   Do not edit `docs/architecture-overview.md`; list any change it needs under
   "Proposed changes to the architecture overview" in architecture.md.
