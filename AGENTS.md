# CameraButton — agent rules

Shared rules and skills are gitignored links into agent-workflow (`bash ../agent-workflow/scripts/link-project.sh .`); app values live in `agent-kit.env`.

## Rules — `.agents/rules/`

| Rule | When to read |
| - | - |
| [project.md](.agents/rules/project.md) | *always* — this app's overrides of the shared rules and skills (theme, build, git, device notes); wins over them |
| [build-and-format.md](.agents/rules/build-and-format.md) | *always* — `FORMAT_CHECK=0` (match file style) and verify the code compiles before done |
| [branch-pr-policy.md](.agents/rules/branch-pr-policy.md) | *always* — branches, commits and PRs (`GIT_FLOW` in `agent-kit.env`) |
| [artemis-mobile-testing.md](.agents/rules/artemis-mobile-testing.md) | *on demand* — using ARTEMIS MCP tools |
| [parallel-agents.md](.agents/rules/parallel-agents.md) | the user asks for agents in parallel worktrees |

## Skills — `.agents/skills/`

Shared: `android-device-test` (+ ARTEMIS key rotation), `compose-screenshot-test` (+ CLI preview render), `material3-expressive`, `cmp-best-practices`, `fix-issue`, `workspace-cleanup`, `project-onboarding-setup`. Read a skill's `SKILL.md` when its task comes up.
