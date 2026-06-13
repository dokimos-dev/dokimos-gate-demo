package com.example.support;

import dev.langchain4j.service.Result;
import dev.langchain4j.service.SystemMessage;

/**
 * The support agent, defined as a LangChain4j AI Service. It returns {@link Result} rather than a
 * plain {@code String} so the evaluations can read back the tools the model actually called, not
 * just its final words.
 *
 * <p>The system message asks the agent to look a booking up before changing it. That instruction is
 * what the trajectory gate protects: weaken it and the agent stops calling {@code lookupBooking},
 * the trajectory changes, and the gate goes red.
 */
public interface SupportAgent {

    /**
     * Handles one support request.
     *
     * @param userMessage the customer's message
     * @return the agent's reply, with the executed tool calls attached
     */
    @SystemMessage({
        "You are an airline support agent.",
        "Always look a booking up with the lookup tool before you cancel it, to confirm it exists.",
        "Use the tools for any booking lookup or change, and never invent booking details."
    })
    Result<String> chat(String userMessage);
}
