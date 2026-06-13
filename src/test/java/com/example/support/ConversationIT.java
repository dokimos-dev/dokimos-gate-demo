package com.example.support;

import static org.assertj.core.api.Assertions.assertThat;

import dev.dokimos.core.EvalResult;
import dev.dokimos.core.EvalTestCase;
import dev.dokimos.core.JudgeLM;
import dev.dokimos.core.conversation.AggregationStrategy;
import dev.dokimos.core.conversation.ConversationSimulator;
import dev.dokimos.core.conversation.ConversationTrajectory;
import dev.dokimos.core.conversation.ConversationalApplication;
import dev.dokimos.core.conversation.LLMSimulatedUser;
import dev.dokimos.core.conversation.Message;
import dev.dokimos.core.conversation.TrajectoryEvaluationCriteria;
import dev.dokimos.core.conversation.TrajectoryEvaluator;
import dev.dokimos.langchain4j.LangChain4jSupport;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/**
 * A multi-turn check. A simulated user -- itself an LLM -- holds a short conversation with the
 * memory-backed agent, then a judge scores the whole trajectory for satisfaction, resolution, and
 * tone. This exercises the agent across turns, where a single-shot check cannot.
 *
 * <p>Integration-tagged: it runs under {@code mvn verify} and needs {@code OPENAI_API_KEY}.
 */
@Tag("integration")
@EnabledIfEnvironmentVariable(named = "OPENAI_API_KEY", matches = ".+")
class ConversationIT {

    @Test
    void handlesACancellationConversation() {
        JudgeLM judge = LangChain4jSupport.asJudge(SupportAgentFactory.model());
        SupportAgent agent = SupportAgentFactory.createWithMemory(BookingStore.withSampleData());

        LLMSimulatedUser user = LLMSimulatedUser.builder()
                .judge(judge)
                .persona("A traveler who needs to cancel booking 123-456 and wants to hear that it is done.")
                .behaviorGuidelines("Keep messages short. End the conversation once the agent confirms the cancellation.")
                .build();

        ConversationalApplication application = trajectory ->
                Message.assistant(agent.chat(trajectory.lastUserMessage().content()).content());

        ConversationTrajectory trajectory = ConversationSimulator.builder()
                .simulatedUser(user)
                .application(application)
                .scenario("A customer cancels a booking and asks for confirmation.")
                .initialMessage("Hi, I need to cancel my booking 123-456.")
                .maxTurns(4)
                .build()
                .simulate();

        TrajectoryEvaluator evaluator = TrajectoryEvaluator.builder()
                .name("Conversation Quality")
                .threshold(0.7)
                .judge(judge)
                .criteria(List.of(
                        TrajectoryEvaluationCriteria.userSatisfaction(),
                        TrajectoryEvaluationCriteria.problemResolution(),
                        TrajectoryEvaluationCriteria.professionalTone()))
                .aggregationStrategy(AggregationStrategy.MEAN)
                .includePerCriterionScores(true)
                .build();

        EvalResult result =
                evaluator.evaluate(EvalTestCase.builder().actualOutput("trajectory", trajectory).build());

        assertThat(result.success()).as("%s", result.reason()).isTrue();
    }
}
