package com.example.support;

import dev.dokimos.core.Assertions;
import dev.dokimos.core.Dataset;
import dev.dokimos.core.Evaluator;
import dev.dokimos.core.Example;
import dev.dokimos.core.Experiment;
import dev.dokimos.core.ExperimentResult;
import dev.dokimos.core.Task;
import dev.dokimos.core.agents.ToolCall;
import dev.dokimos.core.evaluators.agents.ToolEfficiencyEvaluator;
import dev.dokimos.core.evaluators.agents.ToolErrorEvaluator;
import dev.dokimos.core.evaluators.agents.ToolTrajectoryEvaluator;
import dev.dokimos.langchain4j.LangChain4jSupport;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/**
 * The regression gate. It runs the support agent over a few booking scenarios, scores the tool
 * calls it made with three deterministic evaluators, and asserts the scores have not regressed
 * against the committed baseline. A real regression -- the agent stops calling a tool, calls the
 * wrong one, or starts erroring -- fails {@code mvn test} and the pull request build alike.
 *
 * <p>The agent calls a live model, so the test is skipped when {@code OPENAI_API_KEY} is absent. The
 * evaluators and the gate are deterministic; only the agent's tool choices are live, and the gate's
 * statistical comparison absorbs ordinary run-to-run noise.
 */
@EnabledIfEnvironmentVariable(named = "OPENAI_API_KEY", matches = ".+")
class TrajectoryGateTest {

    @Test
    void toolTrajectoriesDoNotRegress() {
        SupportAgent agent = SupportAgentFactory.create(BookingStore.withSampleData());

        Dataset dataset = Dataset.builder()
                .name("support-trajectory")
                .description("Booking lookup and cancellation scenarios")
                .addExample(Example.builder()
                        .input("input", "Cancel my booking 123-456.")
                        .expectedOutput(
                                "toolCalls",
                                List.of(
                                        ToolCall.of("lookupBooking", Map.of("bookingNumber", "123-456")),
                                        ToolCall.of("cancelBooking", Map.of("bookingNumber", "123-456"))))
                        .build())
                .addExample(Example.builder()
                        .input("input", "What is the status of booking 789-012?")
                        .expectedOutput(
                                "toolCalls", List.of(ToolCall.of("lookupBooking", Map.of("bookingNumber", "789-012"))))
                        .build())
                .addExample(Example.builder()
                        .input("input", "Please cancel booking 555-001.")
                        .expectedOutput(
                                "toolCalls",
                                List.of(
                                        ToolCall.of("lookupBooking", Map.of("bookingNumber", "555-001")),
                                        ToolCall.of("cancelBooking", Map.of("bookingNumber", "555-001"))))
                        .build())
                .build();

        // For each example, run the agent and hand its executed tool calls to the evaluators.
        Task task = example ->
                LangChain4jSupport.toAgentTrace(agent.chat(example.input())).toOutputMap();

        List<Evaluator> evaluators = List.of(
                ToolTrajectoryEvaluator.builder().build(),
                ToolErrorEvaluator.builder().build(),
                ToolEfficiencyEvaluator.builder().build());

        ExperimentResult result = Experiment.builder()
                .name("support-trajectory")
                .dataset(dataset)
                .task(task)
                .evaluators(evaluators)
                .build()
                .run();

        Assertions.assertNoRegression(result, "support-trajectory");
    }
}
