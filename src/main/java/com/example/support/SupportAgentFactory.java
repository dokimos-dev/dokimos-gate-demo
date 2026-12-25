package com.example.support;

import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.tool.ToolArgumentsErrorHandler;
import dev.langchain4j.service.tool.ToolExecutionErrorHandler;

/**
 * Builds the {@link SupportAgent} and its model against OpenAI. The model id is pinned so a gate run
 * is comparable to the baseline it is checked against; in production pin a dated snapshot for the
 * same reason.
 */
public final class SupportAgentFactory {

    private SupportAgentFactory() {}

    /**
     * Builds a single-turn support agent over the given store, used by the trajectory gate and the
     * task-completion check.
     *
     * @param store the booking store the agent's tools act on
     * @return a new agent
     */
    public static SupportAgent create(BookingStore store) {
        return AiServices.builder(SupportAgent.class)
                .chatModel(model())
                .tools(new BookingTools(store))
                .toolArgumentsErrorHandler(ToolArgumentsErrorHandler.sendExceptionMessageToLlm())
                .toolExecutionErrorHandler(ToolExecutionErrorHandler.failInvocationUnlessVisibleToLlm())
                .build();
    }

    /**
     * Builds a support agent that remembers the conversation, used by the multi-turn check.
     *
     * @param store the booking store the agent's tools act on
     * @return a new agent with chat memory
     */
    public static SupportAgent createWithMemory(BookingStore store) {
        return AiServices.builder(SupportAgent.class)
                .chatModel(model())
                .tools(new BookingTools(store))
                .toolArgumentsErrorHandler(ToolArgumentsErrorHandler.sendExceptionMessageToLlm())
                .toolExecutionErrorHandler(ToolExecutionErrorHandler.failInvocationUnlessVisibleToLlm())
                .chatMemory(MessageWindowChatMemory.withMaxMessages(20))
                .build();
    }

    /**
     * Builds the shared OpenAI model, reading its key from {@code OPENAI_API_KEY}. It also serves as
     * the judge for the LLM-backed checks.
     *
     * @return the chat model
     */
    public static ChatModel model() {
        return OpenAiChatModel.builder()
                .apiKey(System.getenv("OPENAI_API_KEY"))
                .modelName("gpt-5.4-mini")
                .build();
    }
}
