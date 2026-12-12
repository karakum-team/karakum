# Local Puller implementation roadmap

This is the milestone plan for the [Local Puller MVP architecture](./Local_puller.md). Use the [implementation walkthrough](./Local_puller_steps.md) for the order of small changes and how to verify each one.

Complete the stages in order, including each stage's exit check, before continuing to the next. Stage 2 work already started may remain, but is on hold until Stage 1 is complete.

**Starting point:** Karakum has the architecture document, a Gradle wrapper, and GitHub Actions for its existing modules, but no Local Puller implementation. The plan proposes a standalone Kotlin/JVM build under `tools/local-puller/` to keep the Puller out of Karakum's root build. Both use JDK 21. The deployed Puller and its configuration live outside any sandbox checkout.

| Stage | What to build | Exit check |
| --- | --- | --- |
| 1. Validate the architecture | Check the target Linux host, Docker Sandboxes, Codex non-interactive authentication with the current ChatGPT account and the intended custom API-key option, artifact export, and the GitHub operations the workflow requires. | A harmless task runs in a disposable sandbox on the intended host. The host can collect its output and remove the sandbox without exposing GitHub write credentials or personal files. Record any unmet assumption before depending on it. |
| 2. Establish the JVM CLI | Add a standalone Gradle build, a one-shot entry point, configuration validation, and logging. Run locally with no GitHub connection. | The CLI runs and exits on JDK 21; invalid configuration fails before any external call. Karakum's build and CI are unchanged. |
| 3. Model and claim an issue | Implement state transitions and maintainer authorization, select one eligible issue, connect to GitHub in read-only mode first, then add non-overlapping claims. | An authorized issue is selected deterministically; unauthorized or edited issues are ignored. A second invocation cannot claim another issue while the first is running. |
| 4. Execute in isolation | Manage one sandbox per attempt, check out a pinned base commit, build the task prompt, and run Codex with a timeout, a structured response, and an explicitly selected ChatGPT or custom API-key authentication mode. | A throwaway issue produces artifacts or a typed blocked/failed outcome. The Puller attempts cleanup on every normal exit path, and the agent has no publishing credentials. |
| 5. Validate and publish | Validate artifacts on the host without executing them, publish a dedicated branch and linked draft PR, and report the issue outcome. Let GitHub Actions independently verify the change. | Accepted artifacts create one draft PR; rejected artifacts don't publish. Blocked and failed issues have a clear reason. Human review still controls merging. |
| 6. Recover and schedule | Reconcile interrupted claims and partial publications, clean up orphaned sandboxes, bound transient retries, and deploy a systemd timer. | Injected interruptions recover without duplicate PRs. A timed run completes the issue-to-draft flow in a test repo, and a human merge is reflected as `ai:done`. |

## Rollout boundary

Use fixtures and a disposable GitHub repository before enabling write mode for Karakum. Keep the timer off until recovery is verified: the first unattended run should exercise a workflow already tested manually, not be its first end-to-end attempt. If the sandbox, auth, or cost assumptions in the architecture don't hold on the intended host, record the gap rather than silently switching to host execution or another authentication mode. API-key inference is explicitly selected and may incur separate charges.
