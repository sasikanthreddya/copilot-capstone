---
mode: agent
description: Step 1 - Analyse a Jira story, write requirements.md and publish to Jira
tools: ['atlassian', 'editFiles']
---
Jira issue: ${input:issueKey}

1. Read the issue (summary, description, parent epic, comments) with the Atlassian MCP tools.
2. Ask me up to 5 clarifying questions, one at a time. Wait for each answer.
3. Write `docs/stories/${input:issueKey}/requirements.md` with these sections:
   - Story summary (with the Jira key and link)
   - Functional requirements (FR-1, FR-2, ...)
   - Non-functional requirements (NFR-1, NFR-2, ...)
   - Acceptance criteria (Given / When / Then)
   - Assumptions
   - Open questions
   - Clarifications (each question I answered, with my answer)
4. Show me the file and wait for my approval.
5. After I approve, add a comment to the Jira issue titled
   "Agreed requirements (Copilot Step 1)" containing the functional and
   non-functional requirements and the acceptance criteria.
   Do not change the issue's summary, description or status.
6. Tell me the git commands to commit the file.
