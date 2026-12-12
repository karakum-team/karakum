# Local Puller implementation walkthrough

Start here from the current checkout. The [roadmap](./Local_puller_roadmap.md) defines the milestones; the [architecture](./Local_puller.md) defines the intended behavior. Work through one checkbox at a time: read the relevant code or documentation, make the smallest change that demonstrates the behavior, and run the **Check** before moving on. Paths under `tools/local-puller/` and commands targeting that build are proposed, not already present.

## 1. Validate the architecture before relying on it

- [x] **Read the existing build entry points.** Open [Gradle settings](../../settings.gradle.kts), the [wrapper version](../../gradle/wrapper/gradle-wrapper.properties), and [Karakum CI](../../.github/workflows/ci.yml). **Check:** Identify where Karakum's modules are included and where CI selects JDK 21. The Puller can have its own Gradle settings without changing either.

  The root settings include `karakum`, `karakum-schema`, and `karakum-gradle-plugin`. The wrapper uses Gradle 9.4.0. Both CI jobs select Temurin JDK 21 with `actions/setup-java`; the Puller's standalone settings can be selected with `-p tools/local-puller` without changing the root settings or CI.
- [ ] **Check the intended Linux host.** Record the installed Java, Docker, Sandbox CLI, and Codex CLI versions or note what is missing. Confirm hardware, subscription, and usage prerequisites against the documented tooling. **Check:** Distinguish Docker Engine availability from actual Docker Sandboxes availability; verify JDK 21 is available for the Puller.

  Host probe (2026-12-12): Ubuntu 24.04.5 x86-64, JDK 21.0.13.1, Docker CLI 29.10.2, and `sbx` 0.56.0. KVM is enabled and accessible to the user via an ACL; the user is not in the `kvm` group. The user initialized the global network policy after an initial creation attempt reported it missing; sandbox creation subsequently succeeded (see below). Codex is not on PATH (the VS Code bundled binary previously reported 0.170.0). Docker Engine availability, account subscription and usage assumptions remain unverified. Docker CLI installation does not itself establish sandbox availability.
- [x] **Create and remove one empty sandbox.** Use the supported CLI commands manually before wrapping them in Kotlin. **Check:** The sandbox appears in the CLI listing while running and disappears after removal.

  On 2026-12-12, `sbx` 0.56.0 created `karakum-puller-probe` with `sbx --no-input create --name karakum-puller-probe --skills off --static-mcp none shell` and no workspace path. `sbx --no-input ls` showed it running with no workspace; `sbx --no-input rm --force karakum-puller-probe` removed it, and a subsequent listing was empty. This confirms lifecycle operations, not the isolation boundary or network policy behavior.
- [ ] **Check the isolation boundary.** Inspect the sandbox's mounts, environment, and network access without using real secrets as probes. **Check:** There is no host home, host Docker socket, Puller configuration, or GitHub write credential; confirm the intended network restrictions actually apply.
- [ ] **Run a harmless non-interactive Codex prompt.** Try a tiny file change against a disposable fixture, using supported ChatGPT authentication without copying personal host files into the sandbox. **Check:** Record which authentication flow worked, what credentials the workload can access, and whether the intended unattended usage and cost assumptions hold.
- [ ] **Export one fixture artifact.** Retrieve the harmless file change through the supported CLI or export mechanism. **Check:** The host can inspect the output without sharing a personal directory or handing the sandbox GitHub write credentials.
- [ ] **Check the GitHub API surface.** In hub4j's docs and a disposable repo, check issue and PR listing, maintainer identity and issue-edit evidence, label and comment operations, draft creation, and merge metadata. **Check:** Identify any operation needing a narrow REST fallback, and confirm how to get reliable authorization evidence before designing claims around it.

Keep the results as implementation notes when doing these spikes. A failure only blocks work that depends on that capability: the standalone CLI and local fixtures can still be developed without live sandbox or GitHub access.

## 2. Make a tiny CLI run locally

- [x] **Create a standalone Gradle build.** Add `tools/local-puller/settings.gradle.kts` and `tools/local-puller/build.gradle.kts` with Kotlin/JVM and a JDK 21 toolchain; leave the root settings alone. **Check:** `./gradlew -p tools/local-puller help` configures the new build.
- [x] **Add a one-shot `main`.** Apply the Gradle application plugin, then add `src/main/kotlin/.../Main.kt` with one startup message and a clean exit. **Check:** `./gradlew -p tools/local-puller run` prints once and exits. Trace how Gradle finds `main`.

  The application plugin's `mainClass` points to `io.github.sgrishchenko.karakum.localpuller.MainKt`, the JVM class generated for the top-level `main` in `Main.kt`. The `run` task starts that entry point; the check printed `Local Puller starting` once and exited successfully.
- [x] **Parse the smallest YAML config.** Start by reading only the target repository and base branch from an explicit config path. **Check:** A local fixture loads; no network calls are made. Trace the values from YAML to the Kotlin config object.

  The application takes a single config path and passes it to `loadConfig`, which reads the YAML mapping into a `Configuration` containing `repository` and `baseBranch`. Running the fixture printed `example/project` and `main`; the application performs no network calls. Gradle may need network access to download its distribution and dependencies.
- [ ] **Reject invalid config.** First reject missing required values and malformed repository identifiers; add other configuration fields alongside the features that use them. **Check:** A malformed fixture exits nonzero before any adapter runs.
- [ ] **Replace the startup message with structured logging.** Add SLF4J and Logback; keep credentials separate from YAML and out of logs. **Check:** A local run logs the repository and outcome, not the config contents or secret values.

## 3. Select and claim one issue

- [ ] **Model issue and workflow state.** Add a small issue snapshot and the allowed transitions as pure Kotlin. **Check:** Run `./gradlew -p tools/local-puller test` with a test that accepts `ai:ready` → `ai:implementing` and rejects `ai:ready` → `ai:done`.
- [ ] **Implement authorization against fixtures.** Use the verified GitHub metadata from Stage 1 to bind trusted maintainer approval to the issue content snapshot; don't parse approval from issue text. **Check:** Trusted unchanged approval passes; an untrusted actor, a later edit, and stale approval for a retry do not.
- [ ] **Implement `IssueSelector` against fixtures.** Consider only open, authorized issues with exactly one workflow label (`ai:ready`). Use a stable ordering, such as lowest issue number first. **Check:** An unordered fixture list returns one predictable issue or no match when none qualify.
- [ ] **Read issues through `GitHubClient`.** Use hub4j to map paginated GitHub results into the same snapshots and exclude PR entries returned by issue listings. **Check:** In the disposable repo, a manual dry run prints the selected issue number but makes no writes; a candidate on a later page is not missed.
- [ ] **Add a process-wide lock on the deployment host.** Hold it for the entire invocation before claim or recovery. **Check:** Start a second invocation while the first holds the lock; the second exits without GitHub writes.
- [ ] **Add one claim operation.** Re-read the issue before writing and verify the approval, snapshot, and current state still match. Account for non-transactional label writes, preserving non-workflow labels; don't launch a sandbox unless the claim is confirmed. **Check:** A fixture client simulating an issue edit or a partial label update starts no sandbox; a successful claim leaves only `ai:implementing` as the workflow label.
- [ ] **Record a stable attempt identity.** Before sandbox creation, persist the issue number, approved snapshot reference, and attempt ID in trusted workflow metadata so a later run can correlate the attempt with its sandbox and publication. **Check:** A fresh invocation can read the attempt record without relying on process memory or trusting a user-written comment.

## 4. Run one task inside a sandbox

- [ ] **Wrap one process invocation.** Use `ProcessBuilder` with an argument list and capture the exit code and bounded output. **Check:** A harmless command receives a string with spaces and shell metacharacters as one literal argument.
- [ ] **Add timeout handling.** End a timed-out process and classify the outcome separately from a normal exit. **Check:** A deliberately slow fixture process produces a timeout instead of hanging the invocation.
- [ ] **Wrap sandbox creation and removal.** Track the task-specific sandbox identity, apply configured resource limits and network policy, and attempt removal in `finally`. **Check:** Confirm the configured limits on a fixture sandbox; force an exception after creation and verify removal is still attempted.
- [ ] **Prepare the checkout inside the sandbox.** Resolve the configured base branch to a commit on the trusted side and pass the pinned commit to the checkout step. **Check:** The fixture checkout's `HEAD` matches that commit even if the branch moves afterwards.
- [ ] **Build the prompt from a trusted template.** Insert the authorized issue snapshot as data, and keep target repository instructions inside the sandbox. **Check:** Prompt output is readable and issue text never becomes CLI flags or host commands.
- [ ] **Decode the structured result.** Model `success`, `blocked`, and `failed`; reject malformed, oversized, or contradictory output. **Check:** Saved fixtures exercise each outcome without calling Codex. An agent's success or test claims do not authorize publication.
- [ ] **Connect `AgentExecutor` to the proven sandbox invocation.** Run the harmless fixture task with the prompt and decode the result; export only the agreed outputs. **Check:** One run returns a result and artifact, another takes the timeout path, and both attempt sandbox cleanup. Neither publishes anything.

## 5. Validate artifacts and publish a draft

- [ ] **Inspect an export without executing it.** Have `ArtifactValidator` compare the proposed change against the pinned base and enforce path, file-type, size, and sensitive-file rules. **Check:** A small expected diff passes; fixtures with traversal, unsafe symlinks, oversized content, or a protected path are rejected.
- [ ] **Wire the local orchestration path.** Route `success` through artifact validation, and map `blocked`, `failed`, timeout, and invalid artifacts to explicit outcomes without any real publish calls yet. **Check:** With fixture adapters, only validated success reaches the publisher boundary.
- [ ] **Publish a dedicated branch from the trusted side.** Recheck authorization against the processed snapshot before pushing. Use a deterministic issue branch name and transfer only the validated changes, without running target scripts or hooks on the host. **Check:** Only the expected branch moves; an edit to the issue or an unexpected existing head prevents the push.
- [ ] **Create or reuse a linked draft PR.** Look up the issue association and expected head/base before creating a PR; write `ai:review` only after a matching draft exists. **Check:** Calling publication twice for the same attempt yields one linked draft PR.
- [ ] **Report non-success outcomes.** Add an issue summary for blocked or failed runs, distinguishing a request for human input from an execution failure. **Check:** Neither case creates a branch or PR, and neither is picked up again without fresh maintainer authorization.
- [ ] **Inspect independent CI.** Use a harmless draft PR and compare the triggered checks with [Karakum's CI workflow](../../.github/workflows/ci.yml). **Check:** The intended checks run through `pull_request` with unprivileged access; no privileged workflow or agent credentials are needed to test the change.

## 6. Recover interrupted work and schedule it

- [ ] **Recover a stale claim.** Define how to recognize an abandoned attempt using GitHub state and stable attempt identifiers. Reconcile conflicting workflow labels conservatively; leave ambiguous cases for a maintainer. **Check:** An interrupted claim can be reported without silently reauthorizing an edited or failed issue.
- [ ] **Recover a branch published before PR creation.** Resume from the expected validated branch only when its identity matches the attempt. **Check:** Interrupt after push; rerunning does not overwrite unrelated work or make a second branch.
- [ ] **Recover a PR created before the label or summary update.** Reuse the matching PR and repair the missing issue state or report. **Check:** Interrupt after draft creation; rerunning leaves one PR and one execution summary.
- [ ] **Remove orphaned sandboxes.** Reconcile only Puller-owned sandbox IDs from interrupted attempts. **Check:** A simulated restart removes the known orphan and leaves unrelated sandboxes alone.
- [ ] **Bound infrastructure retries.** Retry only classified transient failures within configured limits, reconciling ambiguous writes before retrying them. **Check:** A simulated temporary read failure recovers, and persistent failures exit rather than looping.
- [ ] **Reflect a human merge.** Read the associated PR's merge status before moving `ai:review` to `ai:done`. **Check:** An open draft or closed-unmerged PR does not mark the issue done; a human-merged PR does.
- [ ] **Install and manually start a systemd oneshot service.** Run the packaged CLI from a trusted installation with separate config and credentials. **Check:** The journal records a complete invocation and the service exits; an overlapping manual run still hits the lock.
- [ ] **Verify the default branch protection.** Configure required review and checks, with no bypass for the Puller's identity. **Check:** The Puller can create a draft but cannot write directly to the default branch or merge without human approval.
- [ ] **Enable the timer for the disposable repo first.** **Check:** Observe one authorized issue reach a draft with independent CI, one unauthorized issue stay untouched, and a rerun create no duplicate. Verify that only a human can merge before enabling the timer for Karakum.
