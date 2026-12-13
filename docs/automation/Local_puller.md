# Local AI Software Factory — MVP Architecture

## 1. Overview

A lightweight, locally hosted system for automated implementation of GitHub Issues in a public GitHub repository using AI coding agents.

The MVP covers the following workflow:

**GitHub Issue → AI implementation → Tests → Draft Pull Request → Human review.**

The system uses GitHub as a task tracker and persistent workflow state storage, while a local Kotlin/JVM application orchestrates task execution.

### Design principles

- Minimize infrastructure and operational costs.
- Use the current ChatGPT Plus account for Codex inference.
- Prefer mainstream, well-documented technologies.
- Keep orchestration deterministic.
- Execute AI agents in isolated, disposable environments.
- Maintain clear trust boundaries.
- Keep humans in control of merging changes.
- Avoid unnecessary architectural complexity.

## 2. Technology stack

| Component | Technology |
|---|---|
| Task tracker | GitHub Issues |
| Workflow state | GitHub Labels |
| Orchestration | Kotlin |
| Runtime | JVM (JDK 21 LTS) |
| Build system | Gradle Kotlin DSL |
| Scheduling | systemd timer |
| GitHub API integration | hub4j/github-api |
| External process management | Java ProcessBuilder |
| Execution environment | Docker Sandboxes (`sbx`) |
| Isolation | Dedicated microVM per task |
| Coding agent | OpenAI Codex CLI |
| Agent authentication | ChatGPT Plus sign-in |
| Agent instructions | `AGENTS.md` |
| Agent prompts | Markdown |
| Version control | Git CLI |
| Configuration | YAML |
| Logging | SLF4J + Logback |
| CI | GitHub-hosted Actions |
| Human approval | GitHub Pull Request review |

## 3. High-level architecture

```text
GitHub
├── Issues
├── Labels
├── Pull Requests
└── GitHub-hosted Actions
          ▲
          │ GitHub API / Git
          ▼
Local Linux Host
├── systemd timer
└── Local Puller (Kotlin/JVM)
    ├── GitHub integration
    ├── Workflow state management
    ├── Task orchestration
    ├── Sandbox management
    └── Artifact validation and publishing
              │
              │ sbx CLI
              ▼
        Disposable Sandbox (microVM)
        ├── Codex CLI
        ├── Repository clone
        ├── Development tools
        └── Build and tests
              │
              ▼
        OpenAI inference
```

### GitHub

GitHub provides persistent task and workflow state storage.

- Issues represent development tasks.
- Labels represent workflow states.
- Pull Requests represent implementation results.
- GitHub-hosted Actions provide deterministic quality gates.

### Local Puller

A trusted Kotlin/JVM CLI application running on the local Linux host.

The application is triggered periodically by a systemd timer, processes at most one eligible task per invocation, and terminates after execution.

The Puller is responsible for deterministic orchestration, authorization, workflow state transitions, sandbox lifecycle management, and publishing implementation results.

### Execution sandbox

Each task executes inside a dedicated, disposable Docker Sandbox backed by a microVM.

The sandbox contains Codex CLI, a repository clone, project dependencies, and required development tools.

The sandbox is destroyed after task completion, including unsuccessful executions.

### Coding agent

Codex is responsible for analyzing task requirements, inspecting the repository, implementing changes, and running tests.

The agent produces implementation artifacts and a structured execution result.

The agent does not manage GitHub workflow states, publish changes, or merge Pull Requests.

## 4. Application modules

The application is organized into logical modules with clearly defined responsibilities.

| Module | Responsibility |
|---|---|
| `GitHubClient` | GitHub API operations, including Issues, labels, comments, and Pull Requests |
| `IssueSelector` | Discovery and selection of eligible Issues |
| `AuthorizationPolicy` | Check eligibility from the current workflow label |
| `WorkflowStateMachine` | Definition and validation of workflow state transitions |
| `TaskOrchestrator` | Coordination of the complete task execution lifecycle |
| `SandboxManager` | Sandbox creation, configuration, execution, and cleanup |
| `AgentExecutor` | Codex invocation, timeout management, and structured result collection |
| `PromptBuilder` | Preparation of task-specific instructions and repository context |
| `ArtifactValidator` | Validation of untrusted implementation artifacts |
| `PullRequestPublisher` | Branch publication and Draft Pull Request creation |
| `RecoveryManager` | Detection and recovery of interrupted or incomplete executions |
| `Configuration` | Application configuration and validation |

Workflow logic should remain independent of GitHub API and sandbox implementation details where practical.

## 5. Workflow state machine

GitHub Labels represent persistent task states.

| State | Description |
|---|---|
| `ai:ready` | Authorized and ready for execution |
| `ai:implementing` | Currently being processed |
| `ai:review` | Implementation completed and Draft PR created |
| `ai:blocked` | Execution requires external intervention or clarification |
| `ai:failed` | Execution terminated unsuccessfully |
| `ai:done` | Implementation accepted and merged |

### State transitions

```text
ai:ready
    │
    ▼
ai:implementing
    ├──► ai:review ──► ai:done
    ├──► ai:blocked
    └──► ai:failed

ai:blocked ──► ai:ready
ai:failed  ──► ai:ready
```

A blocked task requires human intervention, such as requirements clarification, an architectural decision, or resolution of an external dependency.

A failed task represents an unsuccessful execution attempt, such as a process failure, timeout, or unsuccessful implementation.

Blocked and failed tasks require explicit maintainer authorization before being retried.

The Puller controls automated state transitions. A person with GitHub permission to apply labels authorizes execution or a retry by applying `ai:ready`. GitHub enforces who can apply labels; the Puller does not inspect the actor or maintain a separate approval record. A retry requires removing the blocked or failed workflow label and applying `ai:ready`.

Each task should have exactly one workflow state label. Since GitHub label updates are not transactional, the Puller must detect and reconcile inconsistent states.

## 6. Task execution lifecycle

1. Retrieve open Issues with the `ai:ready` label.
2. Select an Issue whose only workflow label is `ai:ready`.
3. Re-read and claim the Issue, capturing its current title and body for the attempt.
4. Transition the Issue to `ai:implementing`.
5. Create a dedicated sandbox.
6. Clone the repository from a trusted base revision.
7. Prepare task-specific agent instructions.
8. Execute Codex in non-interactive mode.
9. Collect the agent result and implementation artifacts.
10. Validate the artifacts.
11. Re-read the Issue, compare its title and body with the captured task content, and publish changes to a dedicated branch only if they match and the expected workflow state remains valid.
12. Create a Draft Pull Request linked to the Issue.
13. Update the Issue state and publish an execution summary.
14. Destroy the sandbox.

For blocked or failed executions, the Puller publishes the corresponding reason, updates the Issue state, and cleans up the execution environment.

Human review and merging are performed through GitHub.

## 7. Agent execution contract

The agent returns a structured result with one of the following outcomes:

| Outcome | Description |
|---|---|
| `success` | Implementation artifacts are available for validation |
| `blocked` | External intervention is required |
| `failed` | Implementation could not be completed |

The result may contain:

- Implementation summary.
- Test execution results.
- Blocking reason.
- Clarification questions.
- Failure details.

Agent results are treated as untrusted input.

The Puller independently validates the result and determines the appropriate workflow state. A successful agent response alone is not sufficient to authorize artifact publication.

## 8. Security architecture

The target repository is public. Repository contents, Issues, comments, dependencies, and agent-generated artifacts must be considered potentially untrusted.

### Trust boundaries

| Component | Trust level |
|---|---|
| Local Puller and its configuration | Trusted |
| `ai:ready` label | Authorization relies on GitHub repository label permissions |
| GitHub API responses containing user content | Untrusted |
| Target repository contents | Untrusted |
| Coding agent | Untrusted |
| Sandbox execution environment | Untrusted |
| Agent-generated artifacts | Untrusted |

### Host isolation

- Execute agents exclusively inside isolated microVMs.
- Use a dedicated sandbox for each task.
- Do not expose host directories, personal files, SSH keys, or the host Docker socket.
- Do not expose Puller source code or configuration to agents.
- Restrict sandbox access to the host OS and local network.
- Restrict outbound network access where practical.
- Apply execution timeouts and resource limits.
- Destroy sandboxes after execution.

### Authentication and authorization

- Treat `ai:ready` as authorization; rely on GitHub repository permissions to control who can apply it. Do not infer approval from Issue or comment text.
- Process the current Issue content at claim, including edits made after the label was applied. No historical approval record or actor permission check is required.
- Before publication, compare a fresh Issue read with the title and body captured at claim and verify the expected workflow state. Do not publish when they differ or the read fails. This comparison checks current content, not whether an edit was subsequently reverted; GitHub reads and writes are not atomic.
- Use least-privilege GitHub credentials.
- Keep GitHub write credentials outside the sandbox.
- Keep OpenAI authentication credentials outside the sandbox whenever supported.
- Treat any credential accessible inside the sandbox as exposed to the workload, and verify the supported credential boundary before use.
- Protect the default branch.
- Do not allow agents to merge Pull Requests.

### Input and artifact handling

- Treat Issue contents and repository instructions as data, not trusted commands.
- Never interpolate untrusted content into shell commands.
- Use explicit argument lists when starting external processes.
- Do not execute agent-generated scripts on the host.
- Validate artifact paths, file types, sizes, and permitted modifications.
- Prevent path traversal, unsafe symbolic links, and unauthorized changes to sensitive files.
- Publish implementation artifacts through a controlled mechanism.
- Do not trust agent-reported test results as independent verification.

GitHub-hosted Actions provide independent build and test verification without exposing privileged credentials to untrusted Pull Request code.

## 9. Reliability and operational constraints

The MVP uses a single worker and prevents overlapping executions.

The system must support:

- Idempotent task processing.
- Duplicate execution prevention.
- Duplicate Pull Request prevention.
- Recovery after process or machine restarts.
- Detection of stale `ai:implementing` states.
- Reconciliation of partially completed GitHub operations.
- Bounded retries for transient infrastructure failures.
- Execution timeouts.
- Guaranteed cleanup attempts and recovery of orphaned sandboxes.
- Structured logging without exposing credentials.

GitHub remains the primary persistent source of workflow state.

Deterministic branch naming and Issue-to-PR association should be used to support recovery and reconciliation.

## 10. Configuration

Application configuration should define:

- Target repository.
- Workflow labels.
- Base branch.
- Agent execution timeout.
- Sandbox resource limits.
- Network access policy.
- Maximum retry count.
- Artifact validation rules.
- Prompt templates.

Configuration is maintained separately from the target repository.

Credentials must be stored separately from version-controlled configuration.
ChatGPT sign-in uses the account's plan limits. See [OpenAI's usage and billing guidance](https://help.openai.com/en/articles/20001275-chatgpt-work-and-codex).

## 11. Technical assumptions

The architecture depends on the following capabilities, which require validation before implementation:

- Docker Sandboxes support the local Linux environment and hardware.
- Local sandbox execution is available without additional subscription costs.
- Codex supports authentication through the existing ChatGPT Plus subscription.
- Codex can execute non-interactively inside Docker Sandboxes.
- Sandbox lifecycle operations can be automated through the CLI.
- Authentication credentials can be protected from sandbox workloads.
- Implementation artifacts can be exported without exposing GitHub write credentials.
- Sandbox network access can be sufficiently restricted.
- hub4j supports the required GitHub API operations.
- The intended automation complies with applicable subscription limits and service terms.

## 12. MVP acceptance criteria

The MVP is considered complete when:

- An authorized GitHub Issue can trigger automated implementation.
- Unauthorized Issues are ignored.
- Each task executes inside an isolated, disposable sandbox.
- Codex implements changes using the ChatGPT account.
- Implementation artifacts are validated before publication.
- A Draft Pull Request is created automatically.
- GitHub-hosted Actions independently verify the implementation.
- Blocked and failed tasks are reported through GitHub Issues.
- Interrupted executions can be recovered without creating duplicate Pull Requests.
- GitHub write credentials and personal host data remain inaccessible to the agent.
- Changes cannot be merged without human approval.
- The system can operate without additional paid infrastructure or API inference services.
