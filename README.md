# dokimos-gate-demo

A [Dokimos](https://github.com/dokimos-dev/dokimos) regression gate for a real LangChain4j agent. The agent is an airline support bot with two tools, `lookupBooking` and `cancelBooking`, over an in-memory store. Three checks run against it: a deterministic gate on the tool calls it makes, an LLM-judge check on whether it finished the job, and a simulated multi-turn conversation. The agent calls a live model, so all three need an API key.

## Run it

```bash
export OPENAI_API_KEY='your-key'
mvn verify
```

`mvn test` runs the trajectory gate. `mvn verify` also runs the judge and conversation checks. Without `OPENAI_API_KEY` every test is skipped, since each one calls the model.

## What it checks

- **`TrajectoryGateTest`** runs the agent over a few booking scenarios and scores the tool calls it made with three deterministic evaluators: the trajectory matched the expected sequence, no tool returned an error, and no call was redundant. It then asserts the scores have not regressed against the committed baseline. This is the gate.
- **`TaskCompletionIT`** asks the agent to cancel a booking and report the new status, then has an LLM judge confirm both tasks were actually done. It checks the outcome, not the path.
- **`ConversationIT`** lets a simulated user hold a short cancellation conversation with the agent and has a judge score the whole trajectory for satisfaction, resolution, and tone.

## Make the gate fail

The gate fails when the agent's behavior regresses. Take the `@Tool` annotation off `cancelBooking` in `BookingTools.java` so the model can no longer cancel, then run the gate again:

```
Eval gate FAILED: pass rate 100% -> 33% (-67 pts).
Regressed cases: item-0 Trajectory 1->0.5 (Cancel my booking 123-456.), item-2 Trajectory 1->0.5 (Please cancel booking 555-001.)
To accept this change: re-run with DOKIMOS_UPDATE_BASELINE=true (or -Ddokimos.updateBaseline) and commit src/test/resources/dokimos/baselines/support-trajectory.json
```

The two cancellation cases now stop one tool call short, so their trajectory scores drop and the gate goes red.

`mvn test` fails, and so does the pull request build. The `Eval gate` workflow reports the same verdict as a comment on the PR.

## Accept a change

When the new behavior is the one you want, regenerate the baseline and commit it:

```bash
DOKIMOS_UPDATE_BASELINE=true mvn test
git add src/test/resources/dokimos/baselines/support-trajectory.json
```

## How it works

- `SupportAgent` is a LangChain4j AI Service returning `Result<String>`, wired to OpenAI with `BookingTools` in `SupportAgentFactory`.
- `LangChain4jSupport.toAgentTrace(result)` turns each run's `Result` into a Dokimos `AgentTrace`, whose tool calls the agent evaluators read.
- `TrajectoryGateTest` runs the agent through an `Experiment` and calls `Assertions.assertNoRegression`. The baseline at `src/test/resources/dokimos/baselines/support-trajectory.json` is the committed reference; the first run writes it, later runs compare against it.
- `.github/workflows/eval-gate.yml` runs the checks on every pull request and reports the verdict.

The evaluators and the gate are deterministic. Only the agent's own tool choices are live. If a single case scores much lower, the gate runs it again and fails only if the drop holds up, so one unusual answer does not break the build.

## License

MIT. See [LICENSE](LICENSE).
