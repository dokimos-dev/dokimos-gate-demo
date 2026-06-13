package com.example.support;

import static org.assertj.core.api.Assertions.assertThat;

import dev.dokimos.core.EvalResult;
import dev.dokimos.core.EvalTestCase;
import dev.dokimos.core.JudgeLM;
import dev.dokimos.core.agents.AgentTrace;
import dev.dokimos.core.evaluators.agents.TaskCompletionEvaluator;
import dev.dokimos.langchain4j.LangChain4jSupport;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/**
 * A judge-backed check that the agent actually completed what the customer asked, not just that it
 * called plausible tools. An LLM judge reads the dialog and scores each task as done or not. This is
 * the black-box counterpart to the trajectory gate: it cares about the outcome, not the path.
 *
 * <p>Integration-tagged: it runs under {@code mvn verify} and needs {@code OPENAI_API_KEY}.
 */
@Tag("integration")
@EnabledIfEnvironmentVariable(named = "OPENAI_API_KEY", matches = ".+")
class TaskCompletionIT {

    @Test
    void completesTheCancellationRequest() {
        SupportAgent agent = SupportAgentFactory.create(BookingStore.withSampleData());
        JudgeLM judge = LangChain4jSupport.asJudge(SupportAgentFactory.model());

        String request = "Cancel my booking 123-456 and tell me its new status.";
        AgentTrace trace = LangChain4jSupport.toAgentTrace(agent.chat(request));

        EvalTestCase testCase = EvalTestCase.builder()
                .input(request)
                .actualOutput("output", trace.finalResponse())
                .metadata("tasks", List.of("Cancel booking 123-456", "Tell the customer the booking's new status"))
                .build();

        EvalResult result = TaskCompletionEvaluator.builder()
                .judge(judge)
                .threshold(1.0)
                .build()
                .evaluate(testCase);

        assertThat(result.success()).as("%s", result.reason()).isTrue();
    }
}
