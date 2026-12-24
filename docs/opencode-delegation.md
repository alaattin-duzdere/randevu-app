# OpenCode delegation (for agents only)

Local LLM = zero token cost, but slow, small context (16K), weaker reasoning.
Use it for bulk grunt work (logs, broad scans). Keep reasoning, small edits, and final judgment yourself.
Reply to the user in the user's language.

## Delegate when
- Summarizing long build/test logs or stack traces
- Reading/searching/summarizing a large directory or 4+ files (split into chunks of ≤6 files)
- Large repetitive boilerplate (5+ files) with unambiguous specs (only if not restricted to IDE-native edit tools)

## Do NOT delegate when
- You can finish in ≤3 tool calls yourself
- Small edits (1–3 files) — faster and fewer tokens to do directly
- Architecture, security, complex Spring/Java debugging, or ambiguous design decisions
- Anything involving secrets (`.env`, credentials, tokens)
- Files you are editing yourself right now

## Run
Use a unique `/tmp` output file per invocation (keeps repo clean and prevents parallel overwrites):
```bash
OUT="/tmp/oc-<task>-$$.md"
timeout 300 opencode run --agent <name> --variant <tier> "<task>" < /dev/null > "$OUT" 2>&1
```
Project root: `/home/alaattinduzdere/alaattin-folder/NewThings/AppDatalar/Projects/Randevu-App-Pt2`
(elsewhere: `--dir <root>`)

- **Agents:**
  - `plan`: read-only analysis/search (`primary`; `edit` blocked except plan files — use this for read-only tasks)
  - `build`: edits + running commands (`primary`; use sparingly for large mechanical boilerplate)
  - `explore` / `general`: built-in `subagent`s — do NOT pass to `opencode run --agent` unless overridden to `primary`/`all` in config (otherwise CLI falls back to `build`)
- **Variants (`--variant`):**
  - `fast` (default): bulk read/search, log summaries, `path:line` extraction, mechanical edits (`temperature: 0.2`, `reasoningEffort: "none"`)
  - `balanced`: multi-file cross-checks or moderate analysis (`temperature: 0.4`, `reasoningEffort: "medium"`)
  - `deep`: complex planning/design analysis needing extended reasoning (`temperature: 0.7`, `reasoningEffort: "high"`; slower, use sparingly)
  - If a variant is unavailable, omit `--variant`.
- Run `opencode agent list` only if an agent name fails.
- Do not use `--auto`, `--format json` (extra tokens), `--title`. Use `--model` only if the user asks.
- New session per independent task. `--continue` only for a follow-up to the last task.

## Task prompt (English, ≤10 lines)
Include all of:
1. Goal (one only)
2. Files/dirs (explicit paths; ≤6 files for read-only, ≤3 files per chunk for edits)
3. Mode: `"Read-only; do not edit, run mutating commands, or fetch URLs."` OR allowed edit paths. Always include: `"Work strictly inside repo root. Do not ask questions or enter plan mode; if blocked, stop and report in 3 lines. Write the final lines in your normal response, not only in thinking."`
4. Output cap + format, e.g. `"Max 15 lines. Format: path:line — fact. No prose."`
5. Verify step (edits only): lightweight check only (e.g., `cd apps/backend && ./mvnw test-compile` or `-Dtest=...`); parent runs final tests once.

Example:
```bash
OUT="/tmp/oc-commons-$$.md"
timeout 300 opencode run --agent plan --variant fast "Read apps/backend/src/main/java/RandevuApp/commons/*.java. Read-only; do not edit, run mutating commands, or fetch URLs. Work strictly inside repo root and do not ask questions. Write the final lines in your normal response, not only in thinking. Per file: responsibility, key symbols, dependencies. Max 15 lines. Format: path:line — fact. No prose." < /dev/null > "$OUT" 2>&1
```

Parallel: independent read-only tasks may run in parallel, **each writing to a unique `$OUT` file** (on a single 8 GB GPU, keep to ≤2 concurrent runs since Ollama queues requests). Never run two writers on the same file.
Never combine broad exploration and file writing in one task.

## Verify (proportional to risk)
- Read/summary results: require `path:line` citations; spot-check only the claims you will act on. Reject uncited claims.
- Edits: check `git diff`, then run `cd apps/backend && ./mvnw test` (or targeted `-Dtest=...` if DB/Redis services are down). Trust real terminal output only.
- Never report a change or passing test you did not see.

## Failure
Timeout, permission/question block, empty output, error, or garbage: if empty output (thinking-only response), retry once with `--variant balanced --thinking` or split the task in half.
Still failing: do it yourself. Never loop. Tell the user the command and error.

## Safety
- No secrets read, printed, or edited. No `.env`.
- External network/data-sending actions need user approval.
- No bulk `sed`/`perl`/`awk` edits; have OpenCode use its edit tools.
- OpenCode loads `AGENTS.md` (at the repository root) itself, so project rules there apply to it too.

## Report to user
Short: what was done, files changed, test result, open risks. No fixed template.
