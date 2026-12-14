---
mode: agent
description: Step 2 - Describe a story's architecture change against the shared architecture overview
tools: ['atlassian', 'editFiles', 'codebase']
---
Jira issue: ${input:issueKey}

1. Read `docs/architecture-overview.md` first. It is the single description of the
   whole ECART app: tech stack, frontend, backend services, existing REST APIs,
   data model and cross-cutting concerns. If it is missing, stop and tell me.
2. Read `docs/stories/${input:issueKey}/requirements.md`. If it is missing, stop and tell me to run /requirements first.
3. Check the Jira issue for comments newer than the requirements file. If any change the requirements, tell me before continuing.
4. Design the story as a change to the existing app:
   - Reuse the components, services, APIs, data model, error format, auth and
     logging described in the overview. Use their exact names.
   - Do not invent a new architecture, a new tech stack or new services for this
     story. Add something new only when no existing part can meet a requirement,
     and say why.
5. Write `docs/stories/${input:issueKey}/architecture.md` describing only this
   story's change, with these sections:
   - **Context and goals**: what the story changes, referring to FR/NFR numbers.
   - **Components touched**: each existing component (frontend and backend) from
     the overview that changes, and what changes in it. Mark any new component as NEW.
   - **APIs added or changed**: for each one, method, path, request body,
     response (status and body) and errors (status and `code` in the overview's
     error format). Say whether it is NEW or CHANGED and, if changed, what is
     different from the overview. Existing APIs reused without change are listed
     by name only.
   - **Data changes**: new or changed tables, columns, constraints and migrations,
     or "None".
   - **Sequence diagram** (Mermaid) of the main flow and the main error flow,
     using the component names from the overview.
   - **FR/NFR coverage**: a table mapping every FR and NFR to the components and
     APIs that meet it.
   - **Proposed changes to the architecture overview**: a separate list of every
     change this story would need in `docs/architecture-overview.md` (for example
     a new API, column or component), or "None". Do not edit
     `docs/architecture-overview.md` yourself.
6. Show me the file and wait for my approval.
